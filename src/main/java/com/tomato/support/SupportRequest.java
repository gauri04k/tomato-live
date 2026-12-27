package com.tomato.support;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportRequest(
    @NotBlank
    @Size(max = 500)
    String question
) {}