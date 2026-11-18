package ru.coursework.energopay.billing.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ReadingRequest(
        @Min(1)
        @Max(999999999)
        long value
) {}
