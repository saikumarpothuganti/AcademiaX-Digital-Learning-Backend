package com.academiax.payment.service;

import com.academiax.payment.dto.PaymentResponse;
import com.academiax.payment.dto.ProcessPaymentRequest;
import com.academiax.payment.entity.Payment;
import com.academiax.payment.entity.PaymentAuditLog;
import com.academiax.payment.entity.PaymentStatus;
import com.academiax.payment.exception.DuplicatePaymentException;
import com.academiax.payment.exception.InvalidPaymentException;
import com.academiax.payment.exception.PaymentNotFoundException;
import com.academiax.payment.gateway.PaymentGateway;
import com.academiax.payment.gateway.PaymentOrderRequest;
import com.academiax.payment.gateway.PaymentOrderResponse;
import com.academiax.payment.gateway.PaymentRefundRequest;
import com.academiax.payment.gateway.PaymentRefundResponse;
import com.academiax.payment.gateway.PaymentVerifyRequest;
import com.academiax.payment.gateway.PaymentVerifyResponse;
import com.academiax.payment.repository.PaymentAuditLogRepository;
import com.academiax.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final PaymentRepository paymentRepository;
    private final PaymentAuditLogRepository auditLogRepository;
    private final PaymentGateway paymentGateway;

    public PaymentServiceImpl(PaymentRepository paymentRepository,
                              PaymentAuditLogRepository auditLogRepository,
                              PaymentGateway paymentGateway) {
        this.paymentRepository = paymentRepository;
        this.auditLogRepository = auditLogRepository;
        this.paymentGateway = paymentGateway;
    }

    @Override
    public PaymentResponse processPayment(ProcessPaymentRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidPaymentException("Payment amount must be greater than 0");
        }

        if (request.getEnrollmentId() == null || request.getCourseId() == null) {
            throw new InvalidPaymentException("Enrollment ID and Course ID are required");
        }

        String targetStudent = StringUtils.hasText(request.getStudentUsername()) ? request.getStudentUsername() : authenticatedUsername;
        if (!isAdmin(authorities) && !targetStudent.equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to process payment for another student");
        }

        if (paymentRepository.existsByEnrollmentIdAndStatus(request.getEnrollmentId(), PaymentStatus.SUCCESS)) {
            throw new DuplicatePaymentException("Successful payment already exists for enrollment " + request.getEnrollmentId());
        }

        String txnRef = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        Payment payment = new Payment();
        payment.setEnrollmentId(request.getEnrollmentId());
        payment.setStudentUsername(targetStudent);
        payment.setCourseId(request.getCourseId());
        payment.setAmount(request.getAmount());
        payment.setCurrency(StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : "INR");
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionReference(txnRef);

        Payment savedPayment = paymentRepository.save(payment);
        auditLogRepository.save(new PaymentAuditLog(savedPayment.getId(), savedPayment.getEnrollmentId(), "PAYMENT_SUCCESS", "Direct payment processed successfully"));

        return PaymentResponse.fromEntity(savedPayment);
    }

    @Override
    public PaymentOrderResponse createPaymentOrder(PaymentOrderRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidPaymentException("Payment amount must be greater than 0");
        }

        if (request.getEnrollmentId() == null || request.getCourseId() == null) {
            throw new InvalidPaymentException("Enrollment ID and Course ID are required");
        }

        String targetStudent = StringUtils.hasText(request.getStudentUsername()) ? request.getStudentUsername() : authenticatedUsername;
        if (!isAdmin(authorities) && authenticatedUsername != null && !targetStudent.equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to initiate payment order for another student");
        }

        if (paymentRepository.existsByEnrollmentIdAndStatus(request.getEnrollmentId(), PaymentStatus.SUCCESS)) {
            throw new DuplicatePaymentException("Successful payment already exists for enrollment " + request.getEnrollmentId());
        }

        // Reuse existing PENDING payment if present
        Optional<Payment> existingPending = paymentRepository.findByEnrollmentId(request.getEnrollmentId());
        if (existingPending.isPresent() && existingPending.get().getStatus() == PaymentStatus.PENDING) {
            Payment pending = existingPending.get();
            PaymentOrderResponse response = paymentGateway.createOrder(request, pending.getTransactionReference());
            pending.setGatewayOrderId(response.getOrderId());
            paymentRepository.save(pending);
            response.setPaymentId(pending.getId());
            return response;
        }

        String txnRef = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        PaymentOrderResponse gatewayResponse = paymentGateway.createOrder(request, txnRef);

        Payment payment = new Payment();
        payment.setEnrollmentId(request.getEnrollmentId());
        payment.setStudentUsername(targetStudent);
        payment.setCourseId(request.getCourseId());
        payment.setAmount(request.getAmount());
        payment.setCurrency(StringUtils.hasText(request.getCurrency()) ? request.getCurrency() : "INR");
        payment.setStatus(PaymentStatus.PENDING);
        payment.setTransactionReference(txnRef);
        payment.setGatewayOrderId(gatewayResponse.getOrderId());
        payment.setGatewayStatus("CREATED");

        Payment savedPayment = paymentRepository.save(payment);
        auditLogRepository.save(new PaymentAuditLog(savedPayment.getId(), savedPayment.getEnrollmentId(), "PAYMENT_INITIATED", "Gateway order created: " + gatewayResponse.getOrderId()));

        gatewayResponse.setPaymentId(savedPayment.getId());
        return gatewayResponse;
    }

    @Override
    public PaymentVerifyResponse verifyPayment(PaymentVerifyRequest request, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Payment payment = paymentRepository.findByGatewayOrderId(request.getGatewayOrderId())
                .or(() -> paymentRepository.findByEnrollmentId(request.getEnrollmentId()))
                .orElseThrow(() -> new PaymentNotFoundException("Payment record not found for verification"));

        if (!isAdmin(authorities) && authenticatedUsername != null && !payment.getStudentUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to verify this payment");
        }

        // Idempotency: If already SUCCESS, return success immediately
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return new PaymentVerifyResponse(true, payment.getId(), payment.getEnrollmentId(), payment.getGatewayOrderId(), payment.getGatewayPaymentId(), payment.getTransactionReference(), "SUCCESS", "Payment already verified");
        }

        boolean isValid = paymentGateway.verifyPaymentSignature(request.getGatewayOrderId(), request.getGatewayPaymentId(), request.getGatewaySignature());

        if (!isValid) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Invalid HMAC Signature");
            paymentRepository.save(payment);
            auditLogRepository.save(new PaymentAuditLog(payment.getId(), payment.getEnrollmentId(), "VERIFICATION_FAILED", "Invalid HMAC signature submitted"));
            return new PaymentVerifyResponse(false, payment.getId(), payment.getEnrollmentId(), request.getGatewayOrderId(), request.getGatewayPaymentId(), payment.getTransactionReference(), "FAILED", "Payment signature verification failed");
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setGatewayPaymentId(request.getGatewayPaymentId());
        payment.setGatewaySignature(request.getGatewaySignature());
        payment.setGatewayStatus("CAPTURED");

        paymentRepository.save(payment);
        auditLogRepository.save(new PaymentAuditLog(payment.getId(), payment.getEnrollmentId(), "PAYMENT_SUCCESS", "Payment signature verified and captured"));

        return new PaymentVerifyResponse(true, payment.getId(), payment.getEnrollmentId(), payment.getGatewayOrderId(), request.getGatewayPaymentId(), payment.getTransactionReference(), "SUCCESS", "Payment verified successfully");
    }

    @Override
    public void processWebhookEvent(String payload, String signature) {
        boolean isValid = paymentGateway.verifyWebhookSignature(payload, signature);
        if (!isValid) {
            auditLogRepository.save(new PaymentAuditLog(null, null, "WEBHOOK_VERIFICATION_FAILED", "Invalid webhook signature"));
            throw new InvalidPaymentException("Invalid Webhook Signature");
        }

        auditLogRepository.save(new PaymentAuditLog(null, null, "WEBHOOK_RECEIVED", "Valid webhook received"));
        log.info("Processed valid Razorpay Webhook Event: {}", payload);
    }

    @Override
    public PaymentRefundResponse refundPayment(Long paymentId, String reason, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        if (!isAdmin(authorities)) {
            throw new AccessDeniedException("Only Administrators can initiate refunds");
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment with id " + paymentId + " not found"));

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new InvalidPaymentException("Only SUCCESSFUL payments can be refunded. Current status: " + payment.getStatus());
        }

        PaymentRefundRequest refundRequest = new PaymentRefundRequest(paymentId, payment.getAmount(), reason);
        PaymentRefundResponse response = paymentGateway.refund(refundRequest, payment.getGatewayPaymentId());

        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);
        auditLogRepository.save(new PaymentAuditLog(payment.getId(), payment.getEnrollmentId(), "PAYMENT_REFUNDED", "Refund processed: " + response.getRefundId()));

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment with id " + id + " not found"));

        if (!isAdmin(authorities) && !payment.getStudentUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to view this payment");
        }

        return PaymentResponse.fromEntity(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByEnrollmentId(Long enrollmentId, String authenticatedUsername, Collection<? extends GrantedAuthority> authorities) {
        Payment payment = paymentRepository.findByEnrollmentId(enrollmentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment for enrollment " + enrollmentId + " not found"));

        if (!isAdmin(authorities) && !payment.getStudentUsername().equalsIgnoreCase(authenticatedUsername)) {
            throw new AccessDeniedException("You do not have permission to view this payment");
        }

        return PaymentResponse.fromEntity(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getStudentPayments(String studentUsername) {
        return paymentRepository.findByStudentUsername(studentUsername).stream()
                .map(PaymentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments(Collection<? extends GrantedAuthority> authorities) {
        if (!isAdmin(authorities)) {
            throw new AccessDeniedException("Only Administrators can view all system payments");
        }
        return paymentRepository.findAll().stream()
                .map(PaymentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private boolean isAdmin(Collection<? extends GrantedAuthority> authorities) {
        if (authorities == null) return false;
        return authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));
    }
}
