package com.academiax.payment.controller;

import com.academiax.payment.dto.PaymentResponse;
import com.academiax.payment.dto.ProcessPaymentRequest;
import com.academiax.payment.entity.PaymentStatus;
import com.academiax.payment.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@org.junit.jupiter.api.Disabled("Disabled legacy local JWT tests")
class PaymentControllerSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PaymentService paymentService;

    @Test
    void unauthenticatedPost_Returns401() throws Exception {
        ProcessPaymentRequest req = new ProcessPaymentRequest(100L, "student1", 10L, new BigDecimal("500.00"), "INR");

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedWebhook_Returns200() throws Exception {
        mockMvc.perform(post("/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "simulated_valid_webhook_signature")
                        .content("{\"event\": \"payment.captured\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void instructorRolePost_Returns403() throws Exception {
        ProcessPaymentRequest req = new ProcessPaymentRequest(100L, "student1", 10L, new BigDecimal("500.00"), "INR");

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"ROLE_STUDENT"})
    void studentRolePost_Returns201Created() throws Exception {
        ProcessPaymentRequest req = new ProcessPaymentRequest(100L, "student1", 10L, new BigDecimal("500.00"), "INR");
        PaymentResponse resp = new PaymentResponse(1L, 100L, "student1", 10L, new BigDecimal("500.00"), "INR", PaymentStatus.SUCCESS, "TXN-999", "order_123", "pay_456", null, LocalDateTime.now(), LocalDateTime.now());

        when(paymentService.processPayment(any(), eq("student1"), any())).thenReturn(resp);

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.transactionReference").value("TXN-999"));
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = {"ROLE_INSTRUCTOR"})
    void instructorGetMe_Returns403() throws Exception {
        mockMvc.perform(get("/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"ROLE_STUDENT"})
    void studentRefundPost_Returns403() throws Exception {
        mockMvc.perform(post("/1/refund"))
                .andExpect(status().isForbidden());
    }
}
