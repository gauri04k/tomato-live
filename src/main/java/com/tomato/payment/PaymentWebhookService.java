package com.tomato.payment;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomato.order.FoodOrder;
import com.tomato.order.OrderRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentWebhookService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.payment.webhook-secret}")
    private String webhookSecret;

    public PaymentWebhookService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> process(String rawBody, String signatureHeader) {
        verifySignature(rawBody, signatureHeader);

        try {
            JsonNode root = objectMapper.readTree(rawBody);

            String eventId = root.path("id").asText();
            String eventType = root.path("type").asText();

            if (eventId.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing event id");
            }

            if (paymentRepository.findByWebhookEventId(eventId).isPresent()) {
                Map<String, Object> duplicate = new HashMap<>();
                duplicate.put("message", "Event already processed");
                duplicate.put("duplicate", true);
                return duplicate;
            }

            if (!"payment.succeeded".equals(eventType)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment event");
            }

            JsonNode data = root.path("data");
            long orderId = data.path("order_id").asLong(-1);
            BigDecimal amount = data.path("amount").decimalValue();

            if (orderId <= 0 || !data.path("amount").isNumber()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment data");
            }

            FoodOrder order = orderRepository.findByIdForUpdate(orderId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

            if (order.getTotal() == null || order.getTotal().compareTo(amount) != 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount does not match order total");
            }

            if (paymentRepository.findByOrderIdAndStatus(orderId, "SUCCEEDED").isPresent()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This order has already been paid"
                );
            }

            Payment payment = new Payment();
            payment.setOrderId(orderId);
            payment.setAmount(amount);
            payment.setStatus("SUCCEEDED");
            payment.setWebhookEventId(eventId);
            paymentRepository.save(payment);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Payment verified and recorded");
            response.put("duplicate", false);
            response.put("orderId", orderId);
            response.put("paymentStatus", "SUCCEEDED");
            return response;

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook JSON");
        }
    }

    private void verifySignature(String rawBody, String signatureHeader) {
        try {
            if (signatureHeader == null || signatureHeader.isBlank()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing X-Signature");
            }

            String timestamp = null;
            String signature = null;

            for (String part : signatureHeader.split(",")) {
                String[] pair = part.trim().split("=", 2);
                if (pair.length == 2) {
                    if ("t".equals(pair[0])) timestamp = pair[1];
                    if ("v1".equals(pair[0])) signature = pair[1];
                }
            }

            if (timestamp == null || signature == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid signature format");
            }

            long timestampValue = Long.parseLong(timestamp);
            long now = Instant.now().getEpochSecond();

            if (Math.abs(now - timestampValue) > 300) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Webhook timestamp expired");
            }

            String signedPayload = timestamp + "." + rawBody;

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));

            byte[] expected = mac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8));
            byte[] supplied = hexToBytes(signature);

            if (!MessageDigest.isEqual(expected, supplied)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
            }

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Signature verification failed");
        }
    }

    private byte[] hexToBytes(String hex) {
        if (hex == null || hex.length() != 64) {
            throw new IllegalArgumentException("Invalid HMAC length");
        }

        byte[] result = new byte[hex.length() / 2];

        for (int i = 0; i < hex.length(); i += 2) {
            result[i / 2] = (byte) Integer.parseInt(hex.substring(i, i + 2), 16);
        }

        return result;
    }
}
