package com.tomato.dispatch;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RiderOfferRepository extends JpaRepository<RiderOffer, Long> {

    List<RiderOffer> findByRiderIdAndStatusOrderByExpiresAtAsc(
            Long riderId, String status);

    Optional<RiderOffer> findByIdAndRiderId(Long id, Long riderId);

    Optional<RiderOffer> findByOrderIdAndRiderId(Long orderId, Long riderId);

    List<RiderOffer> findByOrderIdAndStatus(Long orderId, String status);

    List<RiderOffer> findByStatusAndExpiresAtBefore(
            String status, LocalDateTime time);
}
