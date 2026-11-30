package com.eventtix.infra;

import com.eventtix.service.PaymentPort;
import com.eventtix.service.PaymentResult;

/**
 * Adapter (L4): makes the vendor's {@link LegacyPaymentGateway} look like our {@link PaymentPort}. It converts cents to
 * euros, turns status strings into {@link PaymentResult}s and turns a vendor exception into a clear refusal, so the
 * booking code never sees the vendor's types. Replacing the vendor changes only this class.
 */
public class GatewayPaymentAdapter implements PaymentPort {
    private final LegacyPaymentGateway gateway;

    public GatewayPaymentAdapter(LegacyPaymentGateway gateway) { this.gateway = gateway; }

    @Override public PaymentResult charge(String customer, long amountCents, String cardToken) {
        if (cardToken == null || cardToken.isBlank()) return PaymentResult.declined("no card was given");
        String answer;
        try {
            answer = gateway.makePayment(customer, amountCents / 100.0, cardToken);
        } catch (RuntimeException e) {
            return PaymentResult.declined("the payment service is not available, try again later");
        }
        if (answer.startsWith("APPROVED:")) return PaymentResult.approved(answer.substring("APPROVED:".length()));
        return PaymentResult.declined(answer.startsWith("DECLINED:") ? answer.substring("DECLINED:".length()) : answer);
    }

    @Override public PaymentResult refund(String paymentReference, long amountCents) {
        boolean ok;
        try {
            ok = gateway.reversePayment(paymentReference, amountCents / 100.0);
        } catch (RuntimeException e) {
            return PaymentResult.declined("the payment service is not available, try again later");
        }
        return ok ? PaymentResult.approved("REFUND-" + paymentReference) : PaymentResult.declined("the payment could not be found");
    }
}
