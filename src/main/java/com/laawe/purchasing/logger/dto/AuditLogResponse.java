package com.laawe.purchasing.logger.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AuditLogResponse(
        UUID idf,
        String serviceName,
        String action,
        String entityName,
        String entityId,
        String username,
        String description,
        String ipAddress,
        String userAgent,
        LocalDateTime createdAt,
        List<AuditLogDetailResponse> details
) {
}
