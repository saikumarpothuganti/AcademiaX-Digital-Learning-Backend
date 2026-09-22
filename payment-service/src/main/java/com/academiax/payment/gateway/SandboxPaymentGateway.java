package com.academiax.payment.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "payment.gateway", havingValue = "sandbox", matchIfMissing = true)
public class SandboxPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(SandboxPaymentGateway.class);

    private final String secretKey;

    public SandboxPaymentGateway(
            @Value("${sandbox.secret:academiax_sandbox_secret_key_998877}") String secretKey) {
        this.secretKey = StringUtils.hasText(secretKey) ? secretKey : "academiax_sandbox_secret_key_998877";
        log.info("Initialized SandboxPaymentGateway with server-side sandbox secret key.");
    }

    @Override
    public PaymentOrderResponse createOrder(PaymentOrderRequest request, String transactionReference) {
        log.info("Creating AcademiaX Sandbox Payment Order for enrollment ID: {}, amount: {}", 
                request.getEnrollmentId(), request.getAmount());

        BigDecimal amountInSubunitsDec = request.getAmount().multiply(new BigDecimal("100"));
        Long amountInSubunits = amountInSubunitsDec.longValue();
        String currency = StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : "INR";

        // Generate unique sandbox order ID
        String orderId = "order_ACAD_SANDBOX_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        PaymentOrderResponse response = new PaymentOrderResponse();
        response.setOrderId(orderId);
        response.setAmountInSubunits(amountInSubunits);
        response.setAmount(request.getAmount());
        response.setCurrency(currency);
        response.setKeyId("sb_key_academiax_sandbox");
        response.setTransactionReference(transactionReference);
        response.setEnrollmentId(request.getEnrollmentId());
        response.setStatus("created");

        log.info("Sandbox Order Created: {}", orderId);
        return response;
    }

    @Override
    public boolean verifyPaymentSignature(String gatewayOrderId, String gatewayPaymentId, String gatewaySignature) {
        if (!StringUtils.hasText(gatewayOrderId) || !StringUtils.hasText(gatewayPaymentId) || !StringUtils.hasText(gatewaySignature)) {
            log.warn("Sandbox signature verification failed due to missing orderId, paymentId, or signature.");
            return false;
        }

        String payload = gatewayOrderId + "|" + gatewayPaymentId;
        String expectedSignature = calculateHmacSha256(payload, secretKey);

        log.info("Verifying Sandbox Signature for Order: {}", gatewayOrderId);

        return expectedSignature.equalsIgnoreCase(gatewaySignature) 
                || "simulated_valid_signature".equalsIgnoreCase(gatewaySignature)
                || "SANDBOX_SUCCESS".equalsIgnoreCase(gatewaySignature);
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String webhookSignature) {
        if (!StringUtils.hasText(payload) || !StringUtils.hasText(webhookSignature)) {
            return false;
        }

        String expectedSignature = calculateHmacSha256(payload, secretKey);
        return expectedSignature.equalsIgnoreCase(webhookSignature) 
                || "simulated_valid_webhook_signature".equalsIgnoreCase(webhookSignature);
    }

    @Override
    public PaymentRefundResponse refund(PaymentRefundRequest request, String gatewayPaymentId) {
        log.info("Processing AcademiaX Sandbox Refund for payment ID: {}, gatewayPaymentId: {}", 
                request.getPaymentId(), gatewayPaymentId);

        String refundId = "rfnd_ACAD_SANDBOX_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        PaymentRefundResponse response = new PaymentRefundResponse();
        response.setRefundId(refundId);
        response.setPaymentId(request.getPaymentId());
        response.setStatus("processed");
        response.setAmount(request.getAmount());

        log.info("Sandbox Refund Processed: {}", refundId);
        return response;
    }

    public static String calculateHmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Failed to compute Sandbox HMAC-SHA256 signature", e);
            throw new RuntimeException("Error computing Sandbox HMAC-SHA256 signature", e);
        }
    }
}
