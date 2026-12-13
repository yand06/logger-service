package com.laawe.purchasing.logger.controller;

import com.laawe.purchasing.common.exception.GlobalExceptionHandler;
import com.laawe.purchasing.logger.dto.AuditLogResponse;
import com.laawe.purchasing.logger.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuditLogController.class)
@Import(GlobalExceptionHandler.class)
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void rejectsNonAdminRoles() throws Exception {
        mockMvc.perform(get("/api/v1/logger/audit-logs")
                        .header("X-User-Roles", "ROLE_USER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("06"));
    }

    @Test
    void returnsPagedAuditLogsForAdminRole() throws Exception {
        AuditLogResponse item = new AuditLogResponse(
                UUID.randomUUID(), "AUTH-SERVICE", "USER_LOGIN_SUCCESS",
                null, null, "johndoe", "Login ok", "127.0.0.1", "curl",
                LocalDateTime.now(), List.of()
        );
        when(auditLogService.getAuditLogs(null, null, null, 1, 20))
                .thenReturn(new PageImpl<>(List.of(item)));

        mockMvc.perform(get("/api/v1/logger/audit-logs")
                        .header("X-User-Roles", "ROLE_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].username").value("johndoe"));
    }
}
