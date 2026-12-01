package com.example.demo.service;

import java.util.Map;

/**
 * Gateway client abstraction for Razorpay Orders API.
 */
public interface RazorpayGatewayClient {

    RazorpayOrderResult createOrder(
            String keyId,
            String keySecret,
            long amountPaise,
            String currency,
            String receipt,
            Map<String, String> notes
    );

    record RazorpayOrderResult(
            String orderId,
            long amountPaise,
            String currency,
            String receipt,
            String status
    ) {
    }
}
