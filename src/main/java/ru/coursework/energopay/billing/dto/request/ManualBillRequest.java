package ru.coursework.energopay.billing.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record ManualBillRequest(
        @Min(1)
        long userId,

        @NotBlank
        @Pattern(regexp = "\\d{4}-\\d{2}")
        String period,

        @Min(1)
        @Max(999999999)
        long currentValue,

        @NotNull
        @DecimalMin("0.01")
        @DecimalMax("99999.99")
        @Digits(integer = 5, fraction = 2)
        BigDecimal tariff
) {}
