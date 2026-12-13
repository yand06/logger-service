package com.laawe.purchasing.logger.dto;

import java.util.UUID;

public record AuditLogDetailResponse(
        UUID idf,
        String fieldName,
        String oldValue,
        String newValue
) {
}
