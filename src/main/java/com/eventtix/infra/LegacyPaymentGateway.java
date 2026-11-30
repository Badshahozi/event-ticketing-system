package com.eventtix.infra;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Stands in for a vendor's old payment library whose API we cannot change: the amount is a double in euros and the
 * answer is a status string. It simulates a bank with test card tokens, and never touches the network.
 * Tokens: tok_visa is approved, tok_declined and tok_broke are refused, tok_error throws, anything else is refused.
 */
public class LegacyPaymentGateway {
    private final AtomicLong counter = new AtomicLong(1000);

    /** @return "APPROVED:&lt;reference&gt;" or "DECLINED:&lt;reason&gt;" */
    public String makePayment(String accountRef, double euros, String cardToken) {
        if ("tok_error".equals(cardToken)) throw new IllegalStateException("gateway timeout");
        if ("tok_visa".equals(cardToken)) return "APPROVED:PAY-" + counter.incrementAndGet();
        if ("tok_broke".equals(cardToken)) return "DECLINED:insufficient funds";
        if ("tok_declined".equals(cardToken)) return "DECLINED:card declined";
        return "DECLINED:unknown card";
    }

    /** @return true when the money was returned */
    public boolean reversePayment(String reference, double euros) {
        return reference != null && reference.startsWith("PAY-");
    }
}
