package com.example.webhookengine.event.exception;

import com.example.webhookengine.common.ErrorResponse.FieldErrorDetail;

import java.util.List;

public class ValidationException extends RuntimeException {

    private final List<FieldErrorDetail> details;

    public ValidationException(List<FieldErrorDetail> details) {
        super("Yêu cầu không đạt điều kiện kiểm tra đầu vào.");
        this.details = List.copyOf(details);
    }

    public List<FieldErrorDetail> details() {
        return details;
    }
}
