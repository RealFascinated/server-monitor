package cc.fascinated.monitor.metrics.vm;

import cc.fascinated.monitor.common.exception.impl.InternalServerException;
import lombok.experimental.UtilityClass;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** One place that sends an HTTP request, applies the single 2xx check and keeps the cause of any failure. */
@UtilityClass
public class VmHttp {
	/**
	 * Sends the request and returns the response body of a 2xx answer.
	 *
	 * @param action what the call does, used to word the failure message (for example "VictoriaMetrics import")
	 * @throws InternalServerException when the call cannot be made or the answer is not 2xx; transport failures
	 *                                 keep their original exception as the cause
	 */
	public static String send(HttpClient httpClient, HttpRequest request, String action) {
		HttpResponse<String> response;
		try {
			response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new InternalServerException("%s was interrupted".formatted(action), ex);
		} catch (IOException ex) {
			throw new InternalServerException("%s failed: %s".formatted(action, ex.getMessage()), ex);
		}
		if (response.statusCode() < 200 || response.statusCode() >= 300) {
			throw new InternalServerException(
					"%s failed with status %d: %s".formatted(action, response.statusCode(), response.body()));
		}
		return response.body();
	}
}
