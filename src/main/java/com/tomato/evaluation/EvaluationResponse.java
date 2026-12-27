package com.tomato.evaluation;

import java.util.List;

public record EvaluationResponse(
    List<Actor> riders,
    List<Actor> restaurants,
    List<Actor> customers
) {
    public record Actor(
        Long id,
        String token,
        Integer capacity
    ) {}
}
