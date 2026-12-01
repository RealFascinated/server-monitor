package cc.fascinated.monitor.common.exception;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Maps application exceptions to API error responses with the matching status code. */
@RestControllerAdvice
@Slf4j
public final class ExceptionControllerAdvice {

    /**
     * Async request took longer than the configured timeout (e.g. slow skin/cape/server lookup).
     * Return 503 so clients can retry; log at WARN since this is an expected condition under load.
     */
    @ExceptionHandler(AsyncRequestTimeoutException.class)
    public ResponseEntity<ErrorResponse> handleAsyncRequestTimeout(AsyncRequestTimeoutException ex) {
        log.warn("Async request timed out: {}", ex.getMessage());
        return error(HttpStatus.SERVICE_UNAVAILABLE, "Request timed out. Please try again.");
    }

    /**
     * An unreadable request body is the client's fault: too large, bad gzip or malformed JSON. A cause that declares
     * its own {@link ResponseStatus} keeps that status, so the web layer decides what a given failure means.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        Throwable declared = declaredCause(ex);
        if (declared != null) {
            return error(statusOf(declared), declared.getMessage());
        }
        return error(HttpStatus.BAD_REQUEST, "Request body could not be read");
    }

    /** A body that fails bean validation is the client's fault; the first field error says what to fix. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("Request body is not valid");
        return error(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return new ResponseEntity<>(new ErrorResponse(status, message), status);
    }

    /**
     * Handle a raised exception.
     *
     * @param ex the raised exception
     * @return the error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(@NonNull Exception ex) {
        HttpStatus status = statusOf(ex);
        if (status == null) {
            if (ex instanceof org.springframework.web.ErrorResponse frameworkError) {
                // Spring's own request failures (missing parameter, wrong method, no resource, ...) carry their status
                status = HttpStatus.resolve(frameworkError.getStatusCode().value());
            } else if (ex instanceof MethodArgumentTypeMismatchException) {
                status = HttpStatus.BAD_REQUEST;
            } else if (ex instanceof UnsupportedOperationException) {
                status = HttpStatus.NOT_IMPLEMENTED;
            } else {
                log.error("An internal error has occurred.", ex);
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            if (status == null) {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }
        }
        String message = ex.getLocalizedMessage();
        if (message == null) {
            message = "An internal error has occurred.";
        }
        return error(status, message);
    }

    /** The status a throwable's class declares on itself, or null when it declares none. */
    private static HttpStatus statusOf(Throwable ex) {
        ResponseStatus declared = ex.getClass().getAnnotation(ResponseStatus.class);
        return declared == null ? null : declared.value();
    }

    /** The first cause that declares its own status, so a wrapper keeps the meaning of what it wraps. */
    private static Throwable declaredCause(Throwable ex) {
        for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
            if (statusOf(cause) != null) {
                return cause;
            }
        }
        return null;
    }
}
