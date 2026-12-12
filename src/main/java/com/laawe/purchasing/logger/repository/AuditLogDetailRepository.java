package com.laawe.purchasing.logger.repository;

import com.laawe.purchasing.logger.entity.AuditLogDetail;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogDetailRepository extends JpaRepository<AuditLogDetail, Long> {
}
