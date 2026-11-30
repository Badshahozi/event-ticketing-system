package com.eventtix.service;

/** The answer of a payment or refund. {@code reference} identifies the payment at the provider. */
public record PaymentResult(boolean ok, String reference, String message) {
    public static PaymentResult approved(String reference) { return new PaymentResult(true, reference, "approved"); }
    public static PaymentResult declined(String reason) { return new PaymentResult(false, null, reason); }
}
