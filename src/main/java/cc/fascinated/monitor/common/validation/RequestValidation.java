package cc.fascinated.monitor.common.validation;

import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

import java.util.Comparator;

/**
 * Bean validation for requests the services receive. REST bodies and MCP tool arguments both end up as the same
 * request records, so the constraints on the records are checked once here instead of in each entry point.
 */
@UtilityClass
public class RequestValidation {

    /**
     * @throws BadRequestException naming the first violated field when the request breaks a constraint
     */
    public static void require(Validator validator, Object request) {
        validator.validate(request).stream()
                .min(Comparator.comparing((ConstraintViolation<Object> violation) -> violation.getPropertyPath().toString()))
                .ifPresent(violation -> {
                    throw new BadRequestException(violation.getPropertyPath() + " " + violation.getMessage());
                });
    }
}
