package com.tomato.support;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping("/orders/{id}/assist")
    public SupportResponse assist(
            @PathVariable Long id,
            @Valid @RequestBody SupportRequest request) {
        return supportService.assist(id, request);
    }

    @PostMapping("/ask")
    public SupportResponse ask(
            @Valid @RequestBody AskSupportRequest request) {

        return supportService.assist(
                request.orderId(),
                new SupportRequest(request.question())
        );
    }
}
