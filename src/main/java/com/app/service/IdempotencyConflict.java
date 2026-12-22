package com.app.service;

public class IdempotencyConflict extends RuntimeException {
    public IdempotencyConflict() {
        super("Этот Idempotency-Key уже использован для другого запроса.");
    }
}