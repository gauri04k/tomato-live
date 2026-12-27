package com.tomato.tracking;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.annotation.PreDestroy;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.server.ResponseStatusException;

import com.tomato.order.FoodOrder;
import com.tomato.order.OrderRepository;
import com.tomato.order.OrderStatus;
import com.tomato.rider.Rider;
import com.tomato.rider.RiderRepository;

@Service
public class OrderTrackingService {

    private static final double AVERAGE_SPEED_KMH = 25.0;

    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(4);

    public OrderTrackingService(
            OrderRepository orderRepository,
            RiderRepository riderRepository) {
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
    }

    public SseEmitter track(Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Order not found");
        }

        SseEmitter emitter = new SseEmitter(0L);
        AtomicReference<Map<String, Object>> previous =
                new AtomicReference<>();

        Runnable updateTask = () -> {
            try {
                Map<String, Object> snapshot = getSnapshot(orderId);

                if (!Objects.equals(previous.get(), snapshot)) {
                    emitter.send(SseEmitter.event()
                            .name("order-update")
                            .data(snapshot));

                    previous.set(snapshot);
                }
            } catch (Exception exception) {
                emitter.completeWithError(exception);
            }
        };

        updateTask.run();

        ScheduledFuture<?> future = scheduler.scheduleWithFixedDelay(
                updateTask, 3, 3, TimeUnit.SECONDS);

        emitter.onCompletion(() -> future.cancel(true));
        emitter.onTimeout(() -> future.cancel(true));
        emitter.onError(error -> future.cancel(true));

        return emitter;
    }

    private Map<String, Object> getSnapshot(Long orderId) {

        FoodOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Order no longer exists"));

        Map<String, Object> result = new HashMap<>();

        result.put("orderId", order.getId());
        result.put("status", order.getStatus());
        result.put("customerId", order.getCustomerId());
        result.put("restaurantId", order.getRestaurantId());
        result.put("riderId", order.getRiderId());
        result.put("total", order.getTotal());
        result.put("createdAt", order.getCreatedAt());

        if (order.getDeliveryLatitude() != null
                && order.getDeliveryLongitude() != null) {
            result.put("deliveryLatitude", order.getDeliveryLatitude());
            result.put("deliveryLongitude", order.getDeliveryLongitude());
        }

        if (order.getRiderId() != null) {
            Rider rider = riderRepository.findById(order.getRiderId())
                    .orElse(null);

            if (rider != null) {
                result.put("riderLatitude", rider.getLatitude());
                result.put("riderLongitude", rider.getLongitude());
                result.put("riderLastLocationAt", rider.getLastLocationAt());

                if (rider.getLatitude() != null
                        && rider.getLongitude() != null
                        && order.getDeliveryLatitude() != null
                        && order.getDeliveryLongitude() != null
                        && order.getStatus() != OrderStatus.DELIVERED
                        && order.getStatus() != OrderStatus.CANCELLED) {

                    double distance = distance(
                            rider.getLatitude(),
                            rider.getLongitude(),
                            order.getDeliveryLatitude(),
                            order.getDeliveryLongitude());

                    int etaMinutes = (int) Math.ceil(
                            distance / AVERAGE_SPEED_KMH * 60.0);

                    result.put("distanceKm",
                            Math.round(distance * 100.0) / 100.0);
                    result.put("etaMinutes", etaMinutes);
                    result.put("estimatedArrival",
                            java.time.LocalDateTime.now()
                                    .plusMinutes(etaMinutes));
                    result.put("etaMethod", "STRAIGHT_LINE_AVERAGE_SPEED");
                }
            }
        }

        return result;
    }

    private double distance(
            double lat1, double lon1,
            double lat2, double lon2) {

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

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }
}