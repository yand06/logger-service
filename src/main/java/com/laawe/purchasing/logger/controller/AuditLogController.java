package com.laawe.purchasing.logger.controller;

import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.logger.dto.AuditLogResponse;
import com.laawe.purchasing.logger.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/logger/audit-logs")
@Tag(name = "Audit Logs", description = "Audit log query endpoints for administrators")
@SecurityRequirement(name = "bearerAuth")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERUSER')")
    @Operation(summary = "List audit logs", description = "Return paginated audit logs filtered by service, username, or action.")
    public ResponseEntity<GenericApiResponse<Page<AuditLogResponse>>> getAuditLogs(
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<AuditLogResponse> result = auditLogService.getAuditLogs(serviceName, username, action, page, size);
        return ResponseEntity.ok(GenericApiResponse.success(result));
    }

    @GetMapping("/{idf}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERUSER')")
    @Operation(summary = "Get audit log detail", description = "Return a single audit log and its field-level changes.")
    public ResponseEntity<GenericApiResponse<AuditLogResponse>> getAuditLogDetail(@PathVariable UUID idf) {
        return ResponseEntity.ok(GenericApiResponse.success(auditLogService.getAuditLogDetail(idf)));
    }
}
