package com.tomato.support;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AskSupportRequest(
    @NotNull Long orderId,
    @NotBlank @Size(max = 500) String question
) {}
