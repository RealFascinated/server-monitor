package cc.fascinated.monitor.alert.preview;

import cc.fascinated.monitor.alert.engine.AlertRuleEngine;
import cc.fascinated.monitor.alert.model.RuleSpec;
import cc.fascinated.monitor.alert.model.SeriesKeys;
import cc.fascinated.monitor.alert.engine.SeriesState;
import cc.fascinated.monitor.alert.rule.AlertRuleDefinition;
import cc.fascinated.monitor.alert.rule.AlertRuleValidator;
import cc.fascinated.monitor.common.validation.RequestValidation;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import cc.fascinated.monitor.metrics.shared.domain.MetricStepPolicy;
import cc.fascinated.monitor.metrics.vm.query.SeriesFetcher;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQuery;
import cc.fascinated.monitor.metrics.vm.query.VmSample;
import cc.fascinated.monitor.metrics.vm.query.VmTimeSeries;
import cc.fascinated.monitor.server.ServerService;
import cc.fascinated.monitor.server.access.role.ServerPermission;
import cc.fascinated.monitor.user.UserRow;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Replays a draft rule over a server's recent history using the same engine live evaluation uses, so the
 * builder shows what the rule would really have done. History comes at query-step resolution.
 */
@Service
public class AlertPreviewService {
    private static final int MAX_SERIES = 10;
    private static final int MAX_POINTS = 480;

    private final SeriesFetcher seriesFetcher;
    private final ServerService serverService;
    private final AlertRuleValidator validator;
    private final Validator beanValidator;

    public AlertPreviewService(SeriesFetcher seriesFetcher, ServerService serverService,
                               AlertRuleValidator validator, Validator beanValidator) {
        this.seriesFetcher = seriesFetcher;
        this.serverService = serverService;
        this.validator = validator;
        this.beanValidator = beanValidator;
    }

    /** Evaluates a draft rule over a recent window and returns the matched series and firing intervals. */
    public AlertPreviewResponse preview(UserRow user, AlertPreviewRequest request) {
        RequestValidation.require(this.beanValidator, request);
        this.serverService.requireServer(user, request.serverId(), ServerPermission.VIEW_METRICS);
        AlertRuleDefinition.Evaluation definition = this.validator.validate(request.metric(), request.labelFilter(),
                request.operator(), request.threshold(), request.recoveryThreshold(), request.windowSeconds());
        Instant to = Instant.now();
        Instant from = to.minus(Duration.ofHours(request.rangeHours()));
        int stepSeconds = (int) MetricStepPolicy.stepSeconds(Duration.between(from, to), MAX_POINTS, 0);

        VictoriaMetricsQuery.Builder query = VictoriaMetricsQuery.builder()
                .metric(definition.metric())
                .serverId(request.serverId())
                .from(from).to(to).step(Duration.ofSeconds(stepSeconds));
        definition.labelFilter().forEach(query::label);

        SeriesFetcher.Result fetched = this.seriesFetcher.fetch(query.build(), MAX_SERIES);

        List<AlertPreviewResponse.PreviewSeries> result = new ArrayList<>();
        int firingCount = 0;
        for (VmTimeSeries series : fetched.series()) {
            AlertPreviewResponse.PreviewSeries replayed = replay(series, definition.spec());
            firingCount += replayed.firing().size();
            result.add(replayed);
        }
        AlertUnit unit = VmMetricCatalog.alertInfoOf(definition.metric()).unit();
        return new AlertPreviewResponse(unit, from.getEpochSecond(), to.getEpochSecond(), stepSeconds, result, firingCount, fetched.truncated());
    }

    static AlertPreviewResponse.PreviewSeries replay(VmTimeSeries series, RuleSpec spec) {
        SeriesState state = new SeriesState(spec.windowSeconds());
        List<Long> timestamps = new ArrayList<>(series.samples().size());
        List<Double> values = new ArrayList<>(series.samples().size());
        List<AlertPreviewResponse.Interval> firing = new ArrayList<>();
        long startedAt = 0;
        double peak = 0;
        long lastTs = 0;
        for (VmSample sample : series.samples()) {
            long ts = sample.timestamp().getEpochSecond();
            lastTs = ts;
            timestamps.add(ts);
            values.add(sample.value());
            AlertRuleEngine.Evaluation evaluation = AlertRuleEngine.evaluate(spec, state, ts, sample.value());
            switch (evaluation.change()) {
                case FIRED -> startedAt = ts;
                case RESOLVED -> firing.add(new AlertPreviewResponse.Interval(startedAt, ts, false, state.worstValue()));
                case NONE, ESCALATED -> {
                }
            }
            peak = state.worstValue();
        }
        if (state.isFiring()) {
            firing.add(new AlertPreviewResponse.Interval(startedAt, lastTs, true, peak));
        }
        return new AlertPreviewResponse.PreviewSeries(SeriesKeys.seriesLabels(series.labels()), timestamps, values, firing);
    }
}
