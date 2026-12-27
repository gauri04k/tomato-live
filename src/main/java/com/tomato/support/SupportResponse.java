package com.tomato.support;

public record SupportResponse(
    Long orderId,
    String orderStatus,
    long orderAgeMinutes,
    String riderStatus,
    String delayCategory,
    String explanation,
    String suggestedResponse
) {}