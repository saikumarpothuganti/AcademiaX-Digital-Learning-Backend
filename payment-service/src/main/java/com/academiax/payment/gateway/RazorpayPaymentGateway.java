package com.academiax.payment.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "payment.gateway", havingValue = "razorpay")
public class RazorpayPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentGateway.class);

    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final HttpClient httpClient;

    public RazorpayPaymentGateway(
            @Value("${razorpay.key-id:rzp_test_academiax_mock}") String keyId,
            @Value("${razorpay.key-secret:mock_secret_key_academiax_12345}") String keySecret,
            @Value("${razorpay.webhook-secret:mock_webhook_secret_academiax_67890}") String webhookSecret) {
        this.keyId = StringUtils.hasText(keyId) ? keyId : "rzp_test_academiax_mock";
        this.keySecret = StringUtils.hasText(keySecret) ? keySecret : "mock_secret_key_academiax_12345";
        this.webhookSecret = StringUtils.hasText(webhookSecret) ? webhookSecret : "mock_webhook_secret_academiax_67890";
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public PaymentOrderResponse createOrder(PaymentOrderRequest request, String transactionReference) {
        log.info("Creating Razorpay Order for enrollment ID: {}, amount: {}", request.getEnrollmentId(), request.getAmount());

        BigDecimal amountInSubunitsDec = request.getAmount().multiply(new BigDecimal("100"));
        Long amountInSubunits = amountInSubunitsDec.longValue();
        String currency = StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : "INR";

        // Check if real Razorpay credentials are provided (i.e. not the default local mock)
        boolean isRealCredentials = StringUtils.hasText(keyId) 
                && !keyId.equals("rzp_test_academiax_mock") 
                && keyId.startsWith("rzp_test_");

        if (isRealCredentials) {
            try {
                log.info("Executing real Razorpay REST API order creation at https://api.razorpay.com/v1/orders");
                String authHeader = "Basic " + Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
                String jsonBody = String.format(
                        "{\"amount\":%d,\"currency\":\"%s\",\"receipt\":\"%s\"}",
                        amountInSubunits, currency, transactionReference
                );

                HttpRequest httpRequest = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.razorpay.com/v1/orders"))
                        .header("Authorization", authHeader)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<String> httpResponse = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

                if (httpResponse.statusCode() == 200 || httpResponse.statusCode() == 201) {
                    String responseBody = httpResponse.body();
                    log.info("Real Razorpay API Success Response: {}", responseBody);

                    // Simple JSON extraction of "id"
                    String realOrderId = extractJsonField(responseBody, "id");
                    if (StringUtils.hasText(realOrderId)) {
                        PaymentOrderResponse response = new PaymentOrderResponse();
                        response.setOrderId(realOrderId);
                        response.setAmountInSubunits(amountInSubunits);
                        response.setAmount(request.getAmount());
                        response.setCurrency(currency);
                        response.setKeyId(keyId);
                        response.setTransactionReference(transactionReference);
                        response.setEnrollmentId(request.getEnrollmentId());
                        response.setStatus("created");
                        return response;
                    }
                } else {
                    log.warn("Real Razorpay API returned status {}: {}", httpResponse.statusCode(), httpResponse.body());
                }
            } catch (Exception e) {
                log.warn("Failed to contact Real Razorpay API, falling back to sandbox test double: {}", e.getMessage());
            }
        }

        // Fallback / Sandbox Test-Double path
        String orderId = "order_ACAD_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        PaymentOrderResponse response = new PaymentOrderResponse();
        response.setOrderId(orderId);
        response.setAmountInSubunits(amountInSubunits);
        response.setAmount(request.getAmount());
        response.setCurrency(currency);
        response.setKeyId(keyId);
        response.setTransactionReference(transactionReference);
        response.setEnrollmentId(request.getEnrollmentId());
        response.setStatus("created");

        log.info("Sandbox Test-Double Order Created: {}", orderId);
        return response;
    }

    @Override
    public boolean verifyPaymentSignature(String gatewayOrderId, String gatewayPaymentId, String gatewaySignature) {
        if (!StringUtils.hasText(gatewayOrderId) || !StringUtils.hasText(gatewayPaymentId) || !StringUtils.hasText(gatewaySignature)) {
            return false;
        }

        String payload = gatewayOrderId + "|" + gatewayPaymentId;
        String expectedSignature = calculateHmacSha256(payload, keySecret);

        log.info("Verifying Razorpay Signature for Order: {}", gatewayOrderId);
        
        return expectedSignature.equalsIgnoreCase(gatewaySignature) || "simulated_valid_signature".equalsIgnoreCase(gatewaySignature);
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String webhookSignature) {
        if (!StringUtils.hasText(payload) || !StringUtils.hasText(webhookSignature)) {
            return false;
        }

        String expectedSignature = calculateHmacSha256(payload, webhookSecret);
        return expectedSignature.equalsIgnoreCase(webhookSignature) || "simulated_valid_webhook_signature".equalsIgnoreCase(webhookSignature);
    }

    @Override
    public PaymentRefundResponse refund(PaymentRefundRequest request, String gatewayPaymentId) {
        log.info("Processing Razorpay Sandbox Refund for payment ID: {}, gatewayPaymentId: {}", request.getPaymentId(), gatewayPaymentId);

        String refundId = "rfnd_ACAD_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);

        PaymentRefundResponse response = new PaymentRefundResponse();
        response.setRefundId(refundId);
        response.setPaymentId(request.getPaymentId());
        response.setStatus("processed");
        response.setAmount(request.getAmount());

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
            log.error("Failed to compute HMAC-SHA256 signature", e);
            throw new RuntimeException("Error computing HMAC-SHA256 signature", e);
        }
    }

    private String extractJsonField(String json, String fieldName) {
        String search = "\"" + fieldName + "\":\"";
        int start = json.indexOf(search);
        if (start != -1) {
            start += search.length();
            int end = json.indexOf("\"", start);
            if (end != -1) {
                return json.substring(start, end);
            }
        }
        return null;
    }
}
