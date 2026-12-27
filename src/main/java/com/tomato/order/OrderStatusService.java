package com.tomato.order;

import com.tomato.payment.PaymentRepository;
import com.tomato.dispatch.DispatchWorker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class OrderStatusService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final DispatchWorker dispatchWorker;

    public OrderStatusService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            DispatchWorker dispatchWorker) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.dispatchWorker = dispatchWorker;
    }

    @Transactional
    public FoodOrder updateStatus(Long orderId, OrderStatus newStatus) {

        FoodOrder order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        OrderStatus current = order.getStatus();

        boolean valid = switch (current) {
            case PLACED -> newStatus == OrderStatus.ACCEPTED
                    || newStatus == OrderStatus.CANCELLED;
            case ACCEPTED -> newStatus == OrderStatus.READY
                    || newStatus == OrderStatus.CANCELLED;
            case READY -> newStatus == OrderStatus.PICKED_UP;
            case PICKED_UP -> newStatus == OrderStatus.DELIVERED;
            default -> false;
        };

        if (!valid) {
            throw new IllegalArgumentException(
                    "Invalid order status transition: " + current + " -> " + newStatus);
        }

        if (newStatus == OrderStatus.ACCEPTED) {
            boolean paid = paymentRepository
                    .findByOrderIdAndStatus(orderId, "SUCCEEDED")
                    .isPresent();

            if (!paid) {
                throw new IllegalStateException(
                        "Payment not completed. Order cannot be accepted.");
            }
        }

        order.setStatus(newStatus);
        FoodOrder saved = orderRepository.save(order);

        // Start dispatch only after the READY status is committed.
        if (newStatus == OrderStatus.READY) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            dispatchWorker.processDispatch(orderId);
                        }
                    });
        }

        return saved;
    }
}
