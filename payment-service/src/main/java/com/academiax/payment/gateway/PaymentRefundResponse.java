package com.academiax.payment.gateway;

import java.math.BigDecimal;

public class PaymentRefundResponse {
    private String refundId;
    private Long paymentId;
    private String status;
    private BigDecimal amount;

    public PaymentRefundResponse() {
    }

    public PaymentRefundResponse(String refundId, Long paymentId, String status, BigDecimal amount) {
        this.refundId = refundId;
        this.paymentId = paymentId;
        this.status = status;
        this.amount = amount;
    }

    public String getRefundId() {
        return refundId;
    }

    public void setRefundId(String refundId) {
        this.refundId = refundId;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
