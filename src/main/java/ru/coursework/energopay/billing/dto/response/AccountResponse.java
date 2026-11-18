package ru.coursework.energopay.billing.dto.response;

import java.math.BigDecimal;

public record AccountResponse(
        long userId,
        long lastReading,
        BigDecimal tariff,
        BigDecimal balance
) {}
