package com.academiax.payment.controller;

import com.academiax.payment.dto.PaymentResponse;
import com.academiax.payment.dto.ProcessPaymentRequest;
import com.academiax.payment.gateway.PaymentOrderRequest;
import com.academiax.payment.gateway.PaymentOrderResponse;
import com.academiax.payment.gateway.PaymentRefundResponse;
import com.academiax.payment.gateway.PaymentVerifyRequest;
import com.academiax.payment.gateway.PaymentVerifyResponse;
import com.academiax.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody ProcessPaymentRequest request,
                                                         Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        PaymentResponse response = paymentService.processPayment(request, username, authorities);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/orders")
    public ResponseEntity<PaymentOrderResponse> createPaymentOrder(@Valid @RequestBody PaymentOrderRequest request,
                                                                   Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        PaymentOrderResponse response = paymentService.createPaymentOrder(request, username, authorities);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentVerifyResponse> verifyPayment(@Valid @RequestBody PaymentVerifyRequest request,
                                                               Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        PaymentVerifyResponse response = paymentService.verifyPayment(request, username, authorities);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody String payload,
                                                @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.processWebhookEvent(payload, signature);
        return ResponseEntity.ok("Webhook Processed Successfully");
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentRefundResponse> refundPayment(@PathVariable Long id,
                                                               @RequestParam(required = false, defaultValue = "Admin Requested Refund") String reason,
                                                               Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        PaymentRefundResponse response = paymentService.refundPayment(id, reason, username, authorities);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long id,
                                                         Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        PaymentResponse response = paymentService.getPaymentById(id, username, authorities);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/enrollment/{enrollmentId}")
    public ResponseEntity<PaymentResponse> getPaymentByEnrollmentId(@PathVariable Long enrollmentId,
                                                                    Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        PaymentResponse response = paymentService.getPaymentByEnrollmentId(enrollmentId, username, authorities);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(Principal principal) {
        String username = principal.getName();
        List<PaymentResponse> responses = paymentService.getStudentPayments(username);
        return ResponseEntity.ok(responses);
    }

    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getAllPayments(Authentication authentication) {
        var authorities = authentication != null ? authentication.getAuthorities() : null;
        List<PaymentResponse> responses = paymentService.getAllPayments(authorities);
        return ResponseEntity.ok(responses);
    }
}
