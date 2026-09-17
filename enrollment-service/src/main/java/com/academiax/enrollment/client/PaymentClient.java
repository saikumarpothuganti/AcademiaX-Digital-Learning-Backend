package com.academiax.enrollment.client;

import com.academiax.enrollment.dto.PaymentOrderRequestDto;
import com.academiax.enrollment.dto.PaymentOrderResponseDto;
import com.academiax.enrollment.dto.PaymentResponseDto;
import com.academiax.enrollment.dto.ProcessPaymentRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service")
public interface PaymentClient {

    @PostMapping
    PaymentResponseDto processPayment(@RequestBody ProcessPaymentRequest request);

    @PostMapping("/orders")
    PaymentOrderResponseDto createPaymentOrder(@RequestBody PaymentOrderRequestDto request);
}
