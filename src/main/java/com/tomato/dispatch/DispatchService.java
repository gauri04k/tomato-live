package com.tomato.dispatch;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.order.FoodOrder;
import com.tomato.order.OrderRepository;
import com.tomato.order.OrderStatus;
import com.tomato.payment.PaymentRepository;
import com.tomato.rider.Rider;
import com.tomato.rider.RiderRepository;
import com.tomato.restaurant.Restaurant;
import com.tomato.restaurant.RestaurantRepository;

@Service
public class DispatchService {

    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;
    private final RestaurantRepository restaurantRepository;
    private final RiderOfferRepository offerRepository;
    private final PaymentRepository paymentRepository;

    public DispatchService(
            OrderRepository orderRepository,
            RiderRepository riderRepository,
            RestaurantRepository restaurantRepository,
            RiderOfferRepository offerRepository,
            PaymentRepository paymentRepository) {
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
        this.restaurantRepository = restaurantRepository;
        this.offerRepository = offerRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public List<RiderOffer> dispatchOrder(Long orderId) {

        FoodOrder order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        if (order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
            throw new IllegalStateException("Order is not available for dispatch");
        }

        if (paymentRepository.findByOrderIdAndStatus(orderId, "SUCCEEDED").isEmpty()) {
            throw new IllegalStateException("Payment is not completed. Dispatch is blocked.");
        }

        Restaurant restaurant = restaurantRepository.findById(order.getRestaurantId())
                .orElseThrow(() -> new IllegalArgumentException("Restaurant not found"));

        Optional<RiderOffer> offer = createNextOffer(order, restaurant);

        if (offer.isEmpty()) {
            throw new IllegalStateException("No eligible riders available");
        }

        return List.of(offer.get());
    }

    private Optional<RiderOffer> createNextOffer(
            FoodOrder order, Restaurant restaurant) {

        LocalDateTime freshnessCutoff = LocalDateTime.now().minusSeconds(60);

        List<Rider> eligibleRiders = riderRepository.findAll().stream()
                .filter(r -> Boolean.TRUE.equals(r.getAvailable()))
                .filter(r -> r.getCapacity() != null && r.getActiveOrders() != null)
                .filter(r -> r.getActiveOrders() < r.getCapacity())
                .filter(r -> r.getLatitude() != null && r.getLongitude() != null)
                .filter(r -> r.getLastLocationAt() != null
                        && r.getLastLocationAt().isAfter(freshnessCutoff))
                .sorted(Comparator.comparingDouble(r ->
                        distance(
                                restaurant.getLatitude(),
                                restaurant.getLongitude(),
                                r.getLatitude(),
                                r.getLongitude())))
                .toList();

        for (Rider rider : eligibleRiders) {

            // Never offer the same order to the same rider twice.
            if (offerRepository.findByOrderIdAndRiderId(
                    order.getId(), rider.getId()).isPresent()) {
                continue;
            }

            RiderOffer offer = new RiderOffer();
            offer.setOrderId(order.getId());
            offer.setRiderId(rider.getId());
            offer.setStatus("PENDING");
            offer.setExpiresAt(LocalDateTime.now().plusSeconds(30));

            return Optional.of(offerRepository.save(offer));
        }

        return Optional.empty();
    }

    @Transactional
    public int processExpiredOffers() {

        List<RiderOffer> expiredOffers =
                offerRepository.findByStatusAndExpiresAtBefore(
                        "PENDING", LocalDateTime.now());

        int reassigned = 0;

        for (RiderOffer oldOffer : expiredOffers) {

            FoodOrder order = orderRepository.findByIdForUpdate(oldOffer.getOrderId())
                    .orElse(null);

            if (order == null) {
                oldOffer.setStatus("EXPIRED");
                offerRepository.save(oldOffer);
                continue;
            }

            // Reload after acquiring the order lock to avoid stale decisions.
            RiderOffer currentOffer = offerRepository.findById(oldOffer.getId())
                    .orElse(null);

            if (currentOffer == null || !"PENDING".equals(currentOffer.getStatus())) {
                continue;
            }

            if (currentOffer.getExpiresAt() == null
                    || currentOffer.getExpiresAt().isAfter(LocalDateTime.now())) {
                continue;
            }

            currentOffer.setStatus("EXPIRED");
            offerRepository.save(currentOffer);

            if (order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
                continue;
            }

            if (paymentRepository.findByOrderIdAndStatus(
                    order.getId(), "SUCCEEDED").isEmpty()) {
                continue;
            }

            Restaurant restaurant = restaurantRepository.findById(order.getRestaurantId())
                    .orElse(null);

            if (restaurant == null) {
                continue;
            }

            Optional<RiderOffer> nextOffer = createNextOffer(order, restaurant);

            if (nextOffer.isPresent()) {
                reassigned++;
            }
        }

        return reassigned;
    }

    @Transactional(readOnly = true)
    public List<RiderOffer> getRiderOffers(Long riderId) {

        return offerRepository.findByRiderIdAndStatusOrderByExpiresAtAsc(
                riderId, "PENDING")
                .stream()
                .filter(o -> o.getExpiresAt() != null)
                .filter(o -> o.getExpiresAt().isAfter(LocalDateTime.now()))
                .toList();
    }

    @Transactional
    public FoodOrder acceptOffer(Long riderId, Long offerId) {

        RiderOffer initialOffer = offerRepository.findByIdAndRiderId(offerId, riderId)
                .orElseThrow(() -> new IllegalArgumentException("Offer not found"));

        FoodOrder order = orderRepository.findByIdForUpdate(initialOffer.getOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        // Check the offer again after locking the order.
        RiderOffer offer = offerRepository.findByIdAndRiderId(offerId, riderId)
                .orElseThrow(() -> new IllegalArgumentException("Offer not found"));

        if (!"PENDING".equals(offer.getStatus())) {
            throw new IllegalStateException("Offer is no longer pending");
        }

        if (offer.getExpiresAt() == null
                || !offer.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("Offer has expired");
        }

        if (order.getStatus() != OrderStatus.READY || order.getRiderId() != null) {
            throw new IllegalStateException("Order has already been assigned");
        }

        if (paymentRepository.findByOrderIdAndStatus(
                order.getId(), "SUCCEEDED").isEmpty()) {
            throw new IllegalStateException("Payment is not completed");
        }

        Rider rider = riderRepository.findByIdForUpdate(riderId)
                .orElseThrow(() -> new IllegalArgumentException("Rider not found"));

        if (rider.getLastLocationAt() == null
                || !rider.getLastLocationAt().isAfter(LocalDateTime.now().minusSeconds(60))) {
            throw new IllegalStateException("Rider is offline. Location update required.");
        }

        if (!Boolean.TRUE.equals(rider.getAvailable())
                || rider.getActiveOrders() >= rider.getCapacity()) {
            throw new IllegalStateException("Rider has no available capacity");
        }

        order.setRiderId(riderId);
        orderRepository.save(order);

        rider.setActiveOrders(rider.getActiveOrders() + 1);
        rider.setAvailable(rider.getActiveOrders() < rider.getCapacity());
        riderRepository.save(rider);

        offer.setStatus("ACCEPTED");
        offerRepository.save(offer);

        List<RiderOffer> otherOffers =
                offerRepository.findByOrderIdAndStatus(order.getId(), "PENDING");

        for (RiderOffer other : otherOffers) {
            other.setStatus("CANCELLED");
        }

        offerRepository.saveAll(otherOffers);

        return order;
    }

    private double distance(
            Double lat1, Double lon1,
            Double lat2, Double lon2) {

        double earthRadius = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadius * c;
    }
}
