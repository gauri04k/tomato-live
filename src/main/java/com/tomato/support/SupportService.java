package com.tomato.support;

import java.time.Duration;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tomato.order.FoodOrder;
import com.tomato.order.OrderRepository;
import com.tomato.rider.Rider;
import com.tomato.rider.RiderRepository;

@Service
public class SupportService {

    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;

    public SupportService(
            OrderRepository orderRepository,
            RiderRepository riderRepository) {
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
    }

    @Transactional(readOnly = true)
    public SupportResponse assist(Long orderId, SupportRequest request) {

        FoodOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        long ageMinutes = order.getCreatedAt() == null
                ? 0
                : Math.max(0, Duration.between(
                        order.getCreatedAt(), LocalDateTime.now()).toMinutes());

        String status = order.getStatus().name();
        String riderStatus = "NOT_ASSIGNED";

        if (order.getRiderId() != null) {
            Rider rider = riderRepository.findById(order.getRiderId()).orElse(null);

            if (rider != null) {
                riderStatus = rider.isOnline() ? "ONLINE" : "OFFLINE";
            } else {
                riderStatus = "RIDER_RECORD_NOT_FOUND";
            }
        }

        String category;
        String explanation;
        String suggestion;

        if ("CANCELLED".equals(status)) {
            category = "ORDER_CANCELLED";
            explanation = "The order is cancelled.";
            suggestion = "Please contact support to understand the cancellation.";
        } else if ("DELIVERED".equals(status)) {
            category = "NO_ACTIVE_DELAY";
            explanation = "The order is marked as delivered.";
            suggestion = "Your order has been delivered. Please let us know if you need further help.";
        } else if ("PLACED".equals(status) && ageMinutes > 10) {
            category = "POSSIBLE_RESTAURANT_DELAY";
            explanation = "The order is still placed and has been open for more than 10 minutes.";
            suggestion = "We are checking with the restaurant about order preparation.";
        } else if ("ACCEPTED".equals(status) && ageMinutes > 20) {
            category = "POSSIBLE_PREPARATION_DELAY";
            explanation = "The order has been accepted but has not moved to READY.";
            suggestion = "We are checking the preparation progress with the restaurant.";
        } else if ("READY".equals(status) && "NOT_ASSIGNED".equals(riderStatus)) {
            category = "POSSIBLE_RIDER_ASSIGNMENT_DELAY";
            explanation = "The order is ready but no rider is assigned.";
            suggestion = "We are checking rider availability for pickup.";
        } else if ("READY".equals(status) && "OFFLINE".equals(riderStatus)) {
            category = "POSSIBLE_RIDER_LOCATION_DELAY";
            explanation = "The assigned rider has not updated their location within 60 seconds.";
            suggestion = "We are checking the rider's latest location.";
        } else if ("PICKED_UP".equals(status) && ageMinutes > 45) {
            category = "POSSIBLE_DELIVERY_DELAY";
            explanation = "The order has been picked up and has been open for more than 45 minutes.";
            suggestion = "We are checking the delivery progress with the rider.";
        } else {
            category = "NO_DELAY_DETECTED";
            explanation = "No delay condition was detected from the available order information.";
            suggestion = "Your order is being processed. Please check the tracking page for updates.";
        }

        return new SupportResponse(
                order.getId(),
                status,
                ageMinutes,
                riderStatus,
                category,
                explanation,
                suggestion
        );
    }
}