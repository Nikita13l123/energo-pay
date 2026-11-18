package ru.coursework.energopay.billing.dto.request;

import jakarta.validation.constraints.NotNull;

public record PaymentRequest(
        @NotNull
        Boolean simulateFailure
) {}
