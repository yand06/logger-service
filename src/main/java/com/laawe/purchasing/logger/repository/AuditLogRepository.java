package com.laawe.purchasing.logger.repository;

import com.laawe.purchasing.logger.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

    public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
