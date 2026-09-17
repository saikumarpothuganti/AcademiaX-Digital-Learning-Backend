package com.academiax.payment.repository;

import com.academiax.payment.entity.Payment;
import com.academiax.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByEnrollmentId(Long enrollmentId);

    List<Payment> findByStudentUsername(String studentUsername);

    boolean existsByEnrollmentIdAndStatus(Long enrollmentId, PaymentStatus status);

    Optional<Payment> findByTransactionReference(String transactionReference);

    Optional<Payment> findByIdAndStudentUsername(Long id, String studentUsername);

    Optional<Payment> findByEnrollmentIdAndStudentUsername(Long enrollmentId, String studentUsername);

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);
}
