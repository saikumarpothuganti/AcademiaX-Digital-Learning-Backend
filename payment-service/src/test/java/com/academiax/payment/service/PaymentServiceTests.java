package com.academiax.payment.service;

import com.academiax.payment.dto.PaymentResponse;
import com.academiax.payment.dto.ProcessPaymentRequest;
import com.academiax.payment.entity.Payment;
import com.academiax.payment.entity.PaymentStatus;
import com.academiax.payment.exception.DuplicatePaymentException;
import com.academiax.payment.exception.InvalidPaymentException;
import com.academiax.payment.exception.PaymentNotFoundException;
import com.academiax.payment.gateway.PaymentGateway;
import com.academiax.payment.gateway.PaymentOrderRequest;
import com.academiax.payment.gateway.PaymentOrderResponse;
import com.academiax.payment.gateway.PaymentRefundResponse;
import com.academiax.payment.gateway.PaymentVerifyRequest;
import com.academiax.payment.gateway.PaymentVerifyResponse;
import com.academiax.payment.repository.PaymentAuditLogRepository;
import com.academiax.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTests {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentAuditLogRepository auditLogRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private List<SimpleGrantedAuthority> studentAuthorities;
    private List<SimpleGrantedAuthority> adminAuthorities;

    @BeforeEach
    void setUp() {
        studentAuthorities = List.of(new SimpleGrantedAuthority("ROLE_STUDENT"));
        adminAuthorities = List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void processPayment_Success() {
        ProcessPaymentRequest request = new ProcessPaymentRequest(100L, "student1", 10L, new BigDecimal("500.00"), "INR");

        when(paymentRepository.existsByEnrollmentIdAndStatus(100L, PaymentStatus.SUCCESS)).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentResponse response = paymentService.processPayment(request, "student1", studentAuthorities);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(100L, response.getEnrollmentId());
        assertEquals("student1", response.getStudentUsername());
        assertEquals(new BigDecimal("500.00"), response.getAmount());
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertNotNull(response.getTransactionReference());
        assertTrue(response.getTransactionReference().startsWith("TXN-"));

        verify(paymentRepository, times(1)).save(any(Payment.class));
    }

    @Test
    void createPaymentOrder_Success() {
        PaymentOrderRequest request = new PaymentOrderRequest(100L, 10L, "student1", new BigDecimal("500.00"), "INR");
        PaymentOrderResponse gatewayResp = new PaymentOrderResponse("order_123", 50000L, new BigDecimal("500.00"), "INR", "key_123", "TXN-12345", 1L, 100L, "created");

        when(paymentRepository.existsByEnrollmentIdAndStatus(100L, PaymentStatus.SUCCESS)).thenReturn(false);
        when(paymentGateway.createOrder(any(), anyString())).thenReturn(gatewayResp);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentOrderResponse response = paymentService.createPaymentOrder(request, "student1", studentAuthorities);

        assertNotNull(response);
        assertEquals("order_123", response.getOrderId());
        assertEquals(1L, response.getPaymentId());
        verify(paymentRepository, times(1)).save(any(Payment.class));
    }

    @Test
    void verifyPayment_Success() {
        PaymentVerifyRequest request = new PaymentVerifyRequest(100L, "order_123", "pay_456", "valid_sig");
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.PENDING, "TXN-123");
        payment.setGatewayOrderId("order_123");

        when(paymentRepository.findByGatewayOrderId("order_123")).thenReturn(Optional.of(payment));
        when(paymentGateway.verifyPaymentSignature("order_123", "pay_456", "valid_sig")).thenReturn(true);

        PaymentVerifyResponse response = paymentService.verifyPayment(request, "student1", studentAuthorities);

        assertNotNull(response);
        assertTrue(response.isValid());
        assertEquals("SUCCESS", response.getStatus());
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        verify(paymentRepository, times(1)).save(payment);
    }

    @Test
    void verifyPayment_InvalidSignature_Fails() {
        PaymentVerifyRequest request = new PaymentVerifyRequest(100L, "order_123", "pay_456", "bad_sig");
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.PENDING, "TXN-123");
        payment.setGatewayOrderId("order_123");

        when(paymentRepository.findByGatewayOrderId("order_123")).thenReturn(Optional.of(payment));
        when(paymentGateway.verifyPaymentSignature("order_123", "pay_456", "bad_sig")).thenReturn(false);

        PaymentVerifyResponse response = paymentService.verifyPayment(request, "student1", studentAuthorities);

        assertNotNull(response);
        assertFalse(response.isValid());
        assertEquals("FAILED", response.getStatus());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    @Test
    void refundPayment_Success_AdminRole() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-123");
        payment.setGatewayPaymentId("pay_456");

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentGateway.refund(any(), eq("pay_456"))).thenReturn(new PaymentRefundResponse("rfnd_123", 1L, "processed", new BigDecimal("500.00")));

        PaymentRefundResponse response = paymentService.refundPayment(1L, "Course Cancelled", "adminUser", adminAuthorities);

        assertNotNull(response);
        assertEquals("rfnd_123", response.getRefundId());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void refundPayment_ForbiddenForStudent() {
        assertThrows(AccessDeniedException.class, () -> paymentService.refundPayment(1L, "Student Refund Request", "student1", studentAuthorities));
    }

    @Test
    void processPayment_InvalidAmount_ZeroOrNegative_ThrowsInvalidPaymentException() {
        ProcessPaymentRequest request = new ProcessPaymentRequest(100L, "student1", 10L, new BigDecimal("0.00"), "INR");

        assertThrows(InvalidPaymentException.class, () -> paymentService.processPayment(request, "student1", studentAuthorities));

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void processPayment_DuplicatePayment_ThrowsDuplicatePaymentException() {
        ProcessPaymentRequest request = new ProcessPaymentRequest(100L, "student1", 10L, new BigDecimal("500.00"), "INR");

        when(paymentRepository.existsByEnrollmentIdAndStatus(100L, PaymentStatus.SUCCESS)).thenReturn(true);

        assertThrows(DuplicatePaymentException.class, () -> paymentService.processPayment(request, "student1", studentAuthorities));

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void getPaymentById_Success_OwnerStudent() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-12345");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        PaymentResponse response = paymentService.getPaymentById(1L, "student1", studentAuthorities);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("student1", response.getStudentUsername());
    }

    @Test
    void getPaymentById_ForbiddenForOtherStudent() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-12345");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class, () -> paymentService.getPaymentById(1L, "otherstudent", studentAuthorities));
    }

    @Test
    void getPaymentById_Success_AdminAccess() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-12345");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        PaymentResponse response = paymentService.getPaymentById(1L, "adminUser", adminAuthorities);

        assertNotNull(response);
        assertEquals("student1", response.getStudentUsername());
    }

    @Test
    void getPaymentById_NotFound_ThrowsPaymentNotFoundException() {
        when(paymentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.getPaymentById(999L, "student1", studentAuthorities));
    }

    @Test
    void getPaymentByEnrollmentId_Success() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-12345");
        when(paymentRepository.findByEnrollmentId(100L)).thenReturn(Optional.of(payment));

        PaymentResponse response = paymentService.getPaymentByEnrollmentId(100L, "student1", studentAuthorities);

        assertNotNull(response);
        assertEquals(100L, response.getEnrollmentId());
    }

    @Test
    void getPaymentByEnrollmentId_ForbiddenForOtherStudent() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-12345");
        when(paymentRepository.findByEnrollmentId(100L)).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class, () -> paymentService.getPaymentByEnrollmentId(100L, "otherstudent", studentAuthorities));
    }

    @Test
    void getStudentPayments_Success() {
        Payment payment = new Payment(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-12345");
        when(paymentRepository.findByStudentUsername("student1")).thenReturn(List.of(payment));

        List<PaymentResponse> responses = paymentService.getStudentPayments("student1");

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals("student1", responses.get(0).getStudentUsername());
    }
}
