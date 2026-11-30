package com.eventtix.service;

/** Our own payment interface (a port). The vendor's gateway is hidden behind an Adapter in the infra layer. */
public interface PaymentPort {
    PaymentResult charge(String customer, long amountCents, String cardToken);
    PaymentResult refund(String paymentReference, long amountCents);
}
