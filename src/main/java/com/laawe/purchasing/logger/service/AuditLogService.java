package com.laawe.purchasing.logger.service;

import com.laawe.purchasing.common.constant.ResponseCode;
import com.laawe.purchasing.common.exception.BusinessException;
import com.laawe.purchasing.common.i18n.Translator;
import com.laawe.purchasing.logger.dto.AuditLogDetailResponse;
import com.laawe.purchasing.logger.dto.AuditLogResponse;
import com.laawe.purchasing.logger.entity.AuditLog;
import com.laawe.purchasing.logger.repository.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(
            String serviceName,
            String username,
            String action,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(serviceName)) {
                predicates.add(cb.equal(cb.upper(root.get("serviceName")), serviceName.trim().toUpperCase()));
            }
            if (StringUtils.hasText(username)) {
                predicates.add(cb.equal(cb.lower(root.get("username")), username.trim().toLowerCase()));
            }
            if (StringUtils.hasText(action)) {
                predicates.add(cb.equal(cb.upper(root.get("action")), action.trim().toUpperCase()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return auditLogRepository.findAll(spec, pageable).map(log -> toResponse(log, false));
    }

    @Transactional(readOnly = true)
    public AuditLogResponse getAuditLogDetail(UUID idf) {
        AuditLog auditLog = auditLogRepository.findByIdf(idf)
                .orElseThrow(() -> new BusinessException(
                        ResponseCode.BAD_REQUEST,
                        Translator.toLocale(ResponseCode.BAD_REQUEST.getMessageKey())
                ));
        return toResponse(auditLog, true);
    }

    private AuditLogResponse toResponse(AuditLog log, boolean includeDetails) {
        List<AuditLogDetailResponse> details = includeDetails
                ? log.getDetails().stream()
                        .map(d -> new AuditLogDetailResponse(
                                d.getIdf(),
                                d.getFieldName(),
                                d.getOldValue(),
                                d.getNewValue()
                        ))
                        .toList()
                : List.of();

        return new AuditLogResponse(
                log.getIdf(),
                log.getServiceName(),
                log.getAction(),
                log.getEntityName(),
                log.getEntityId(),
                log.getUsername(),
                log.getDescription(),
                log.getIpAddress(),
                log.getUserAgent(),
                log.getCreatedAt(),
                details
        );
    }
}
