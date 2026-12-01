package cc.fascinated.monitor.server.ingest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.io.IOException;

/**
 * Thrown while reading an ingest request body that grows past the configured limit.
 */
@ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
public class PayloadTooLargeException extends IOException {
    public PayloadTooLargeException(long limitBytes) {
        super("Request body exceeds the limit of %d bytes".formatted(limitBytes));
    }
}
