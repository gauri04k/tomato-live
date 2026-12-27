package com.tomato.dispatch;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.tomato.order.FoodOrder;

@RestController
public class DispatchController {

    private final DispatchService dispatchService;
    private final DispatchWorker dispatchWorker;

    public DispatchController(
            DispatchService dispatchService,
            DispatchWorker dispatchWorker) {
        this.dispatchService = dispatchService;
        this.dispatchWorker = dispatchWorker;
    }

    @PostMapping("/api/orders/{id}/dispatch")
    public ResponseEntity<Map<String, Object>> dispatchOrder(
            @PathVariable Long id) {

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("orderId", id);
        response.put("status", "QUEUED");
        response.put("message", "Dispatch request accepted for background processing");

        dispatchWorker.processDispatch(id);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/api/riders/{id}/offers")
    public List<RiderOffer> getOffers(@PathVariable Long id) {
        return dispatchService.getRiderOffers(id);
    }

    @PostMapping("/api/riders/{id}/offers/{offerId}/accept")
    public FoodOrder acceptOffer(
            @PathVariable Long id,
            @PathVariable Long offerId) {

        return dispatchService.acceptOffer(id, offerId);
    }
}