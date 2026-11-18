package ru.coursework.energopay.billing.dto.response;

public record ClientResponse(
        long id,
        String fio,
        String email
) {}
