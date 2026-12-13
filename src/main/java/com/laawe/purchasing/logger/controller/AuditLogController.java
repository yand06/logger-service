package com.laawe.purchasing.logger.controller;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.exception.BusinessException;
import com.laawe.purchasing.common.i18n.Translator;
import com.laawe.purchasing.common.response.GenericApiResponse;
import com.laawe.purchasing.logger.dto.AuditLogResponse;
import com.laawe.purchasing.logger.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/logger/audit-logs")
@Tag(name = "Audit Logs", description = "Audit log query endpoints for administrators")
@SecurityRequirement(name = "bearerAuth")
public class AuditLogController {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "SUPERUSER");

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "List audit logs", description = "Return paginated audit logs filtered by service, username, or action.")
    public ResponseEntity<GenericApiResponse<Page<AuditLogResponse>>> getAuditLogs(
            @Parameter(hidden = true) @RequestHeader(name = "X-User-Roles", required = false) String userRoles,
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        verifyAdminRole(userRoles);
        Page<AuditLogResponse> result = auditLogService.getAuditLogs(serviceName, username, action, page, size);
        return ResponseEntity.ok(GenericApiResponse.success(result));
    }

    @GetMapping("/{idf}")
    @Operation(summary = "Get audit log detail", description = "Return a single audit log and its field-level changes.")
    public ResponseEntity<GenericApiResponse<AuditLogResponse>> getAuditLogDetail(
            @Parameter(hidden = true) @RequestHeader(name = "X-User-Roles", required = false) String userRoles,
            @PathVariable UUID idf
    ) {
        verifyAdminRole(userRoles);
        return ResponseEntity.ok(GenericApiResponse.success(auditLogService.getAuditLogDetail(idf)));
    }

    private void verifyAdminRole(String userRoles) {
        if (!StringUtils.hasText(userRoles)) {
            throw new BusinessException(ResponseCode.FORBIDDEN, Translator.toLocale(ResponseCode.FORBIDDEN.getMessageKey()));
        }
        boolean authorized = Arrays.stream(userRoles.split(","))
                .map(String::trim)
                .map(role -> role.startsWith("ROLE_") ? role.substring(5) : role)
                .map(String::toUpperCase)
                .anyMatch(ALLOWED_ROLES::contains);

        if (!authorized) {
            throw new BusinessException(ResponseCode.FORBIDDEN, Translator.toLocale(ResponseCode.FORBIDDEN.getMessageKey()));
        }
    }
}
