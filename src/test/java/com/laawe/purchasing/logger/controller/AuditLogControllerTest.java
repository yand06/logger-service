package com.laawe.purchasing.logger.controller;

import com.laawe.purchasing.common.constant.GatewayHeaders;
import com.laawe.purchasing.common.exception.GlobalExceptionHandler;
import com.laawe.purchasing.common.security.GatewayHeaderAuthenticationFilter;
import com.laawe.purchasing.logger.config.SecurityConfig;
import com.laawe.purchasing.logger.config.SecurityExceptionHandler;
import com.laawe.purchasing.logger.dto.AuditLogResponse;
import com.laawe.purchasing.logger.service.AuditLogService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuditLogController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, SecurityExceptionHandler.class})
@TestPropertySource(properties = "gateway.shared-secret=test-gateway-secret")
class AuditLogControllerTest {

    private static final String GATEWAY_SECRET = "test-gateway-secret";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void withoutGatewayHeadersReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/logger/audit-logs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("07"));
    }

    @Test
    void rejectsNonAdminRoles() throws Exception {
        mockMvc.perform(get("/api/v1/logger/audit-logs")
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_USER"))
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
                        .header(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET)
                        .header(GatewayHeaders.USER_ID, "user-1")
                        .header(GatewayHeaders.USER_ROLES, "ROLE_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].username").value("johndoe"));
    }

    @Test
    void gatewaySecretIsStrippedOnErrorDispatch() throws Exception {
        assertGatewaySecretStripped(DispatcherType.ERROR);
    }

    @Test
    void gatewaySecretIsStrippedOnAsyncDispatch() throws Exception {
        assertGatewaySecretStripped(DispatcherType.ASYNC);
    }

    private void assertGatewaySecretStripped(DispatcherType dispatcherType) throws Exception {
        SecurityContextHolder.clearContext();
        GatewayHeaderAuthenticationFilter filter = new GatewayHeaderAuthenticationFilter(GATEWAY_SECRET);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setDispatcherType(dispatcherType);
        request.addHeader(GatewayHeaders.GATEWAY_SECRET, GATEWAY_SECRET);
        request.addHeader(GatewayHeaders.USER_ID, "user-1");
        request.addHeader(GatewayHeaders.USER_ROLES, "ROLE_ADMIN");
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        HttpServletRequest chained = (HttpServletRequest) filterChain.getRequest();
        assertThat(chained).isNotNull();
        assertThat(chained.getHeader(GatewayHeaders.GATEWAY_SECRET)).isNull();
    }
}
