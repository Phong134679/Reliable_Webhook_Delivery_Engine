package com.example.webhookengine.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        @JsonProperty("error_code") String errorCode,
        @JsonProperty("message") String message,
        @JsonProperty("details") List<FieldErrorDetail> details
) {
    public ErrorResponse(String errorCode, String message) {
        this(errorCode, message, null);
    }

    public record FieldErrorDetail(
            @JsonProperty("field") String field,
            @JsonProperty("reason") String reason
    ) {
    }
}
