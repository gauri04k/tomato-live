package com.tomato.payment;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByWebhookEventId(String webhookEventId);
    Optional<Payment> findByOrderIdAndStatus(Long orderId, String status);
}
