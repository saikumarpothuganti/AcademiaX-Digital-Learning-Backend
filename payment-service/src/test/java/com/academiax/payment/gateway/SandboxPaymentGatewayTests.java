package com.academiax.payment.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SandboxPaymentGatewayTests {

    private SandboxPaymentGateway sandboxGateway;
    private static final String SECRET_KEY = "test_sandbox_secret_key_123";

    @BeforeEach
    void setUp() {
        sandboxGateway = new SandboxPaymentGateway(SECRET_KEY);
    }

    @Test
    void createOrder_Success_GeneratesSandboxOrderId() {
        PaymentOrderRequest request = new PaymentOrderRequest(100L, 10L, "student1", new BigDecimal("500.00"), "INR");

        PaymentOrderResponse response = sandboxGateway.createOrder(request, "TXN-TEST-123");

        assertNotNull(response);
        assertNotNull(response.getOrderId());
        assertTrue(response.getOrderId().startsWith("order_ACAD_SANDBOX_"), "Order ID should start with order_ACAD_SANDBOX_");
        assertEquals(50000L, response.getAmountInSubunits());
        assertEquals(new BigDecimal("500.00"), response.getAmount());
        assertEquals("INR", response.getCurrency());
        assertEquals("sb_key_academiax_sandbox", response.getKeyId());
        assertEquals("created", response.getStatus());
    }

    @Test
    void verifyPaymentSignature_ValidHmac_ReturnsTrue() {
        String orderId = "order_ACAD_SANDBOX_123456";
        String paymentId = "pay_ACAD_SANDBOX_789012";

        String validSignature = SandboxPaymentGateway.calculateHmacSha256(orderId + "|" + paymentId, SECRET_KEY);

        boolean result = sandboxGateway.verifyPaymentSignature(orderId, paymentId, validSignature);

        assertTrue(result, "Valid HMAC signature should pass verification");
    }

    @Test
    void verifyPaymentSignature_SimulatedSuccess_ReturnsTrue() {
        String orderId = "order_ACAD_SANDBOX_123456";
        String paymentId = "pay_ACAD_SANDBOX_789012";

        assertTrue(sandboxGateway.verifyPaymentSignature(orderId, paymentId, "simulated_valid_signature"));
        assertTrue(sandboxGateway.verifyPaymentSignature(orderId, paymentId, "SANDBOX_SUCCESS"));
    }

    @Test
    void verifyPaymentSignature_InvalidHmac_ReturnsFalse() {
        String orderId = "order_ACAD_SANDBOX_123456";
        String paymentId = "pay_ACAD_SANDBOX_789012";

        boolean result = sandboxGateway.verifyPaymentSignature(orderId, paymentId, "invalid_bad_signature");

        assertFalse(result, "Invalid HMAC signature should fail verification");
    }

    @Test
    void verifyPaymentSignature_MissingParams_ReturnsFalse() {
        assertFalse(sandboxGateway.verifyPaymentSignature(null, "pay_123", "sig"));
        assertFalse(sandboxGateway.verifyPaymentSignature("order_123", "", "sig"));
        assertFalse(sandboxGateway.verifyPaymentSignature("order_123", "pay_123", null));
    }

    @Test
    void refund_Success_GeneratesSandboxRefundId() {
        PaymentRefundRequest request = new PaymentRefundRequest(1L, new BigDecimal("500.00"), "Academic Sandbox Refund");

        PaymentRefundResponse response = sandboxGateway.refund(request, "pay_ACAD_SANDBOX_789012");

        assertNotNull(response);
        assertNotNull(response.getRefundId());
        assertTrue(response.getRefundId().startsWith("rfnd_ACAD_SANDBOX_"), "Refund ID should start with rfnd_ACAD_SANDBOX_");
        assertEquals(1L, response.getPaymentId());
        assertEquals("processed", response.getStatus());
        assertEquals(new BigDecimal("500.00"), response.getAmount());
    }
}
