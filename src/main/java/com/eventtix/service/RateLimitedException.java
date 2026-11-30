package com.eventtix.service;

public class RateLimitedException extends RuntimeException {
    public RateLimitedException(String message) { super(message); }
}
