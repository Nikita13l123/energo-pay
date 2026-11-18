package ru.coursework.energopay.billing.dto.response;

import ru.coursework.energopay.billing.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        long id,
        long billId,
        BigDecimal amount,
        PaymentStatus status,
        LocalDateTime createdAt
) {}
