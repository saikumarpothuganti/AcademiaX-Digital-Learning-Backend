package com.academiax.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.time.Duration;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitingFilterTests {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    private RateLimitingFilter rateLimitingFilter;

    @BeforeEach
    void setUp() {
        rateLimitingFilter = new RateLimitingFilter(new ObjectMapper());
        rateLimitingFilter.setCapacity(2); // low capacity for quick testing
        rateLimitingFilter.setRefillDuration(Duration.ofMinutes(1));
    }

    @Test
    void doFilterInternal_WithinLimit_AllowsRequests() throws Exception {
        when(request.getRequestURI()).thenReturn("/login");
        when(request.getRemoteAddr()).thenReturn("192.168.1.100");

        rateLimitingFilter.doFilter(request, response, filterChain);
        rateLimitingFilter.doFilter(request, response, filterChain);

        verify(filterChain, times(2)).doFilter(request, response);
    }

    @Test
    void doFilterInternal_ExceedsLimit_Returns429TooManyRequests() throws Exception {
        when(request.getRequestURI()).thenReturn("/login");
        when(request.getRemoteAddr()).thenReturn("192.168.1.101");
        
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        jakarta.servlet.ServletOutputStream servletOutputStream = new jakarta.servlet.ServletOutputStream() {
            @Override
            public boolean isReady() { return true; }
            @Override
            public void setWriteListener(jakarta.servlet.WriteListener writeListener) {}
            @Override
            public void write(int b) { outputStream.write(b); }
        };
        when(response.getOutputStream()).thenReturn(servletOutputStream);

        // First 2 consume capacity
        rateLimitingFilter.doFilter(request, response, filterChain);
        rateLimitingFilter.doFilter(request, response, filterChain);

        // 3rd exceeds limit
        rateLimitingFilter.doFilter(request, response, filterChain);

        verify(response).setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        verify(filterChain, times(2)).doFilter(request, response);
    }
}
