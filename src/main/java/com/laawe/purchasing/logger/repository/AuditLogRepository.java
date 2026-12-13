package com.laawe.purchasing.logger.repository;

import com.laawe.purchasing.logger.entity.AuditLog;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {
    boolean existsByIdf(UUID idf);

    @EntityGraph(attributePaths = {"details"})
    Optional<AuditLog> findByIdf(UUID idf);
}
