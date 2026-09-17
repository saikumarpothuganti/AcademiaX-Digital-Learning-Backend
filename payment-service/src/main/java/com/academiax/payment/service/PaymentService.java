package com.academiax.payment.service;

import com.academiax.payment.dto.PaymentResponse;
import com.academiax.payment.dto.ProcessPaymentRequest;
import com.academiax.payment.gateway.PaymentOrderRequest;
import com.academiax.payment.gateway.PaymentOrderResponse;
import com.academiax.payment.gateway.PaymentRefundResponse;
import com.academiax.payment.gateway.PaymentVerifyRequest;
import com.academiax.payment.gateway.PaymentVerifyResponse;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;

public interface PaymentService {

    PaymentResponse processPayment(ProcessPaymentRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    PaymentOrderResponse createPaymentOrder(PaymentOrderRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    PaymentVerifyResponse verifyPayment(PaymentVerifyRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    void processWebhookEvent(String payload, String signature);

    PaymentRefundResponse refundPayment(Long paymentId, String reason, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    PaymentResponse getPaymentById(Long id, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    PaymentResponse getPaymentByEnrollmentId(Long enrollmentId, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities);

    List<PaymentResponse> getStudentPayments(String studentUsername);

    List<PaymentResponse> getAllPayments(Collection<? extends GrantedAuthority> authorities);
}
