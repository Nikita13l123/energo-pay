package ru.coursework.energopay.billing.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TariffRequest(
        @NotNull
        @DecimalMin("0.01")
        @DecimalMax("99999.99")
        @Digits(integer = 5, fraction = 2)
        BigDecimal tariff
) {}
