package cc.fascinated.monitor.common.exception.impl;

import lombok.experimental.StandardException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Marks a request that clashes with existing data; answered with 409. */
@StandardException
@ResponseStatus(HttpStatus.CONFLICT)
public class ConflictException extends RuntimeException {}
