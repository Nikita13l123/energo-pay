package ru.coursework.energopay.billing.dto.response;

import ru.coursework.energopay.billing.model.BillStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BillResponse(
        long id,
        long userId,
        String period,
        long previousValue,
        long currentValue,
        long consumption,
        BigDecimal tariff,
        BigDecimal amount,
        BillStatus status,
        LocalDateTime createdAt
) {}
