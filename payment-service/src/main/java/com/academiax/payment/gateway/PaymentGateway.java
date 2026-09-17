package com.academiax.payment.gateway;

public interface PaymentGateway {

    PaymentOrderResponse createOrder(PaymentOrderRequest request, String transactionReference);

    boolean verifyPaymentSignature(String gatewayOrderId, String gatewayPaymentId, String gatewaySignature);

    boolean verifyWebhookSignature(String payload, String webhookSignature);

    PaymentRefundResponse refund(PaymentRefundRequest request, String gatewayPaymentId);
}
