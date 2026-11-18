package ru.coursework.energopay.billing.dto.response;

import java.time.LocalDateTime;

public record ReadingResponse(
        long id,
        String period,
        long previousValue,
        long currentValue,
        long consumption,
        LocalDateTime createdAt
) {}
