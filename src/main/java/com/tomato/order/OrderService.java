package com.tomato.order;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public FoodOrder createOrder(CreateOrderRequest request, String idempotencyKey) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }

        if ((request.deliveryLatitude() == null)
                != (request.deliveryLongitude() == null)) {
            throw new IllegalArgumentException(
                    "Both delivery latitude and longitude must be provided");
        }

        return orderRepository.findByIdempotencyKey(idempotencyKey)
                .orElseGet(() -> {
                    FoodOrder order = new FoodOrder();
                    order.setCustomerId(request.customerId());
                    order.setRestaurantId(request.restaurantId());
                    order.setTotal(request.total());
                    order.setDeliveryLatitude(request.deliveryLatitude());
                    order.setDeliveryLongitude(request.deliveryLongitude());
                    order.setStatus(OrderStatus.PLACED);
                    order.setIdempotencyKey(idempotencyKey);
                    order.setCreatedAt(LocalDateTime.now());

                    return orderRepository.save(order);
                });
    }
}