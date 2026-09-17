package com.academiax.payment.gateway;

public class PaymentVerifyResponse {
    private boolean valid;
    private Long paymentId;
    private Long enrollmentId;
    private String gatewayOrderId;
    private String gatewayPaymentId;
    private String transactionReference;
    private String status;
    private String message;

    public PaymentVerifyResponse() {
    }

    public PaymentVerifyResponse(boolean valid, Long paymentId, Long enrollmentId, String gatewayOrderId, String gatewayPaymentId, String transactionReference, String status, String message) {
        this.valid = valid;
        this.paymentId = paymentId;
        this.enrollmentId = enrollmentId;
        this.gatewayOrderId = gatewayOrderId;
        this.gatewayPaymentId = gatewayPaymentId;
        this.transactionReference = transactionReference;
        this.status = status;
        this.message = message;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(Long enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public String getGatewayOrderId() {
        return gatewayOrderId;
    }

    public void setGatewayOrderId(String gatewayOrderId) {
        this.gatewayOrderId = gatewayOrderId;
    }

    public String getGatewayPaymentId() {
        return gatewayPaymentId;
    }

    public void setGatewayPaymentId(String gatewayPaymentId) {
        this.gatewayPaymentId = gatewayPaymentId;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
