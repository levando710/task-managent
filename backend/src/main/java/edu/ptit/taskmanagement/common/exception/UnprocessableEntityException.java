package edu.ptit.taskmanagement.common.exception;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class UnprocessableEntityException extends ApiException {
    public UnprocessableEntityException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.UNPROCESSABLE_CONTENT, code, message, details);
    }
}
