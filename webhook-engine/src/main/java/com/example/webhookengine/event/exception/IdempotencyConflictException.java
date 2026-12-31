package com.example.webhookengine.event.exception;

public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException() {
        super("Idempotency-Key đã được đăng ký với một nội dung sự kiện khác.");
    }
}
