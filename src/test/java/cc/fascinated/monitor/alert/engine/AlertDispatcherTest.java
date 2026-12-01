package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.destination.AlertDestination;
import cc.fascinated.monitor.alert.destination.AlertDestinationRepository;
import cc.fascinated.monitor.alert.destination.AlertDestinationRow;
import cc.fascinated.monitor.alert.destination.delivery.AlertDestinationTarget;
import cc.fascinated.monitor.alert.destination.delivery.AlertDestinationTargets;
import cc.fascinated.monitor.alert.event.AlertEventRow;
import cc.fascinated.monitor.alert.event.AlertEventService;
import cc.fascinated.monitor.alert.model.AlertNotification;
import cc.fascinated.monitor.alert.model.AlertSignal;
import cc.fascinated.monitor.alert.model.AlertTransition;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.metrics.platform.collector.PlatformMetricsRecorder;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.user.preference.TemperatureUnit;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Drives the dispatcher against a real local webhook and a mocked event log, so the retry and admission rules can be
 * checked with exact timings instead of through the whole ingest pipeline.
 */
class AlertDispatcherTest {
	private static final long DESTINATION_ID = 1;
	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	private final MonitorAlertProperties properties = new MonitorAlertProperties();
	private final AlertEventService eventService = mock(AlertEventService.class);
	private final PlatformMetricsRecorder recorder = mock(PlatformMetricsRecorder.class);
	private final Map<Long, AlertEventRow> eventsByRuleId = new ConcurrentHashMap<>();
	private final CopyOnWriteArrayList<Request> requests = new CopyOnWriteArrayList<>();
	private final AtomicInteger requestCount = new AtomicInteger();

	private HttpServer webhook;
	private AlertDispatcher dispatcher;
	/** Decides the HTTP status for a request, given its zero-based position and the transitions in its body. */
	private volatile ResponsePolicy responsePolicy = (index, transitions) -> 204;
	private volatile CountDownLatch holdFirstRequest;

	private record Request(List<String> transitions, List<String> serverNames, int status) {}

	@FunctionalInterface
	private interface ResponsePolicy {
		int statusFor(int requestIndex, List<String> transitions);
	}

	@BeforeEach
	void setUp() throws Exception {
		this.properties.setCoalesceWindow(Duration.ofMillis(10));
		this.properties.setMaxDeliveryAttempts(3);
		this.properties.setBaseBackoff(Duration.ofMillis(20));
		this.properties.setMaxRetryDelay(Duration.ofMillis(200));

		this.webhook = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		this.webhook.createContext("/hook", this::handle);
		this.webhook.start();

		AlertDestinationRow destination =
				new AlertDestinationRow(1, "ops", AlertDestination.WEBHOOK, "encrypted", Instant.now());
		AlertDestinationRepository destinationRepository = mock(AlertDestinationRepository.class);
		when(destinationRepository.findById(DESTINATION_ID)).thenReturn(Optional.of(destination));
		AlertDestinationTargets targets = mock(AlertDestinationTargets.class);
		when(targets.forDestination(destination)).thenAnswer(invocation -> AlertDestinationTarget.webhook(
				"http://127.0.0.1:%d/hook".formatted(this.webhook.getAddress().getPort()),
				HttpClient.newHttpClient(), Duration.ofSeconds(5)));
		when(this.eventService.apply(any())).thenAnswer(invocation -> {
			AlertSignal signal = invocation.getArgument(0);
			return Optional.of(this.eventsByRuleId.computeIfAbsent(signal.ruleId(), ruleId -> {
				AlertEventRow row = mock(AlertEventRow.class);
				when(row.getId()).thenReturn(ruleId);
				return row;
			}));
		});
		this.dispatcher = new AlertDispatcher(this.properties, this.eventService, destinationRepository, targets,
				this.recorder);
		this.dispatcher.start();
	}

	@AfterEach
	void tearDown() {
		if (this.holdFirstRequest != null) {
			this.holdFirstRequest.countDown();
		}
		this.dispatcher.stop();
		this.webhook.stop(0);
	}

	@Test
	void aRetriedFiringNeverLandsAfterTheResolve() {
		this.properties.setBaseBackoff(Duration.ofMillis(600));
		this.properties.setMaxRetryDelay(Duration.ofMillis(600));
		this.responsePolicy = (index, transitions) -> index == 0 ? 503 : 204;

		this.dispatcher.submit(signal(AlertTransition.FIRING, 1));
		await().atMost(Duration.ofSeconds(5)).until(() -> this.requests.size() == 1);
		this.dispatcher.submit(signal(AlertTransition.RESOLVED, 1));

		await().atMost(Duration.ofSeconds(5)).until(() -> deliveredTransitions().contains("RESOLVED"));
		// the failed FIRING retry is due at ~600ms; it must find itself overtaken and stay silent
		await().during(Duration.ofMillis(1200)).atMost(Duration.ofSeconds(3))
				.untilAsserted(() -> assertThat(deliveredTransitions()).containsExactly("RESOLVED"));
		assertThat(this.requests).hasSize(2);
	}

	@Test
	void aFiringRetryWithNothingNewerIsDelivered() {
		this.responsePolicy = (index, transitions) -> index == 0 ? 503 : 204;

		this.dispatcher.submit(signal(AlertTransition.FIRING, 1));

		await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
				assertThat(deliveredTransitions()).containsExactly("FIRING"));
		assertThat(this.requests).hasSize(2);
		verify(this.eventService).markNotified(anyCollection(), any());
		verify(this.eventService, never()).markFailed(anyCollection(), any());
	}

	@Test
	void retriesStopAtTheConfiguredAttemptCap() {
		this.properties.setMaxDeliveryAttempts(3);
		this.responsePolicy = (index, transitions) -> 503;

		this.dispatcher.submit(signal(AlertTransition.FIRING, 1));

		await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
				verify(this.eventService).markFailed(eq(List.of(1L)), any()));
		await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(2))
				.untilAsserted(() -> assertThat(this.requests).hasSize(3));
		verify(this.eventService, never()).markNotified(anyCollection(), any());
		verify(this.eventService, times(1)).markFailed(anyCollection(), any());
	}

	@Test
	void aPermanentFailureIsNotRetried() {
		this.responsePolicy = (index, transitions) -> 400;

		this.dispatcher.submit(signal(AlertTransition.FIRING, 1));

		await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
				verify(this.eventService).markFailed(eq(List.of(1L)), any()));
		await().during(Duration.ofMillis(400)).atMost(Duration.ofSeconds(2))
				.untilAsserted(() -> assertThat(this.requests).hasSize(1));
	}

	@Test
	void aHugeRetryAfterIsCappedAtTheMaximumRetryDelay() {
		this.properties.setMaxDeliveryAttempts(2);
		this.responsePolicy = (index, transitions) -> index == 0 ? 429 : 204;
		this.retryAfterSeconds = "3600";

		this.dispatcher.submit(signal(AlertTransition.FIRING, 1));

		await().atMost(Duration.ofSeconds(3)).untilAsserted(() ->
				assertThat(deliveredTransitions()).containsExactly("FIRING"));
	}

	@Test
	void aResolveIsAcceptedWhenTheQueueIsFullButFurtherFiringsAreDropped() throws Exception {
		this.properties.setQueueCapacity(1);
		this.holdFirstRequest = new CountDownLatch(1);

		// the worker takes the first signal and stays busy inside the blocked webhook call
		this.dispatcher.submit(signal(AlertTransition.FIRING, 1));
		await().atMost(Duration.ofSeconds(5)).until(() -> this.requestCount.get() == 1);
		this.dispatcher.submit(signal(AlertTransition.FIRING, 2));
		this.dispatcher.submit(signal(AlertTransition.FIRING, 3));
		this.dispatcher.submit(signal(AlertTransition.RESOLVED, 1));
		this.holdFirstRequest.countDown();

		await().atMost(Duration.ofSeconds(5)).until(() -> deliveredTransitions().contains("RESOLVED"));
		assertThat(allServerNames()).contains("rule-1", "rule-2").doesNotContain("rule-3");
		verify(this.recorder, times(1)).recordAlertDropped();
	}

	private void handle(HttpExchange exchange) throws IOException {
		int index = this.requestCount.getAndIncrement();
		String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
		JsonNode alerts = OBJECT_MAPPER.readTree(body).get("alerts");
		List<String> transitions = new java.util.ArrayList<>();
		List<String> serverNames = new java.util.ArrayList<>();
		alerts.forEach(alert -> {
			transitions.add(alert.get("transition").asString());
			serverNames.add(alert.get("serverName").asString());
		});
		if (index == 0 && this.holdFirstRequest != null) {
			try {
				this.holdFirstRequest.await(10, TimeUnit.SECONDS);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		}
		int status = this.responsePolicy.statusFor(index, transitions);
		this.requests.add(new Request(transitions, serverNames, status));
		if (status == 429) {
			exchange.getResponseHeaders().add("Retry-After", this.retryAfterSeconds);
		}
		exchange.sendResponseHeaders(status, -1);
		exchange.close();
	}

	private volatile String retryAfterSeconds = "1";

	/** Transitions the destination accepted, in the order it accepted them. */
	private List<String> deliveredTransitions() {
		return this.requests.stream()
				.filter(request -> request.status() / 100 == 2)
				.flatMap(request -> request.transitions().stream())
				.toList();
	}

	private List<String> allServerNames() {
		return this.requests.stream().flatMap(request -> request.serverNames().stream()).toList();
	}

	private static AlertSignal signal(AlertTransition transition, long ruleId) {
		AlertNotification notification = new AlertNotification(ruleId, "rule", 1, "rule-" + ruleId,
				"http://localhost/servers/1", "monitor_host_cpu_usage", "CPU usage", Map.of(), AlertOperator.MORE_THAN,
				90, 95, AlertUnit.PERCENT, TemperatureUnit.CELSIUS, AlertSeverity.WARNING, transition, 0, null,
				Instant.now());
		return new AlertSignal(transition, ruleId, 1, "series", Set.of(DESTINATION_ID), 95, Instant.now(), null,
				notification);
	}
}
