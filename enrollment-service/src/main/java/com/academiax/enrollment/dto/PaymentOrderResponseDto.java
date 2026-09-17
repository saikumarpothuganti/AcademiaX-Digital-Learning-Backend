package com.academiax.enrollment.dto;

import java.math.BigDecimal;

public class PaymentOrderResponseDto {
    private String orderId;
    private Long amountInSubunits;
    private BigDecimal amount;
    private String currency;
    private String keyId;
    private String transactionReference;
    private Long paymentId;
    private Long enrollmentId;
    private String status;

    public PaymentOrderResponseDto() {
    }

    public PaymentOrderResponseDto(String orderId, Long amountInSubunits, BigDecimal amount, String currency, String keyId, String transactionReference, Long paymentId, Long enrollmentId, String status) {
        this.orderId = orderId;
        this.amountInSubunits = amountInSubunits;
        this.amount = amount;
        this.currency = currency;
        this.keyId = keyId;
        this.transactionReference = transactionReference;
        this.paymentId = paymentId;
        this.enrollmentId = enrollmentId;
        this.status = status;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public Long getAmountInSubunits() {
        return amountInSubunits;
    }

    public void setAmountInSubunits(Long amountInSubunits) {
        this.amountInSubunits = amountInSubunits;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getKeyId() {
        return keyId;
    }

    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
