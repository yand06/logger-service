package com.laawe.purchasing.logger.entity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.laawe.purchasing.logger.constant.AppConstant.*;

@Entity
@Table(name = TABLE_AUDIT_LOG, schema = PUBLIC)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = AUDIT_LOG_ID)
    private Long id;

    @Column(name = AUDIT_LOG_IDF, nullable = false, unique = true)
    private UUID idf;

    @Column(name = AUDIT_LOG_USER_ID)
    private Long userId;

    @Column(name = AUDIT_LOG_USERNAME)
    private String username;

    @Column(name = AUDIT_LOG_SERVICE_NAME)
    private String serviceName;

    @Column(name = AUDIT_LOG_ACTION)
    private String action;

    @Column(name = AUDIT_LOG_ENTITY_NAME)
    private String entityName;

    @Column(name = AUDIT_LOG_ENTITY_ID)
    private String entityId;

    @Column(name = AUDIT_LOG_DESCRIPTION, columnDefinition = TEXT)
    private String description;

    @Column(name = AUDIT_LOG_IP_ADDRESS)
    private String ipAddress;

    @Column(name = AUDIT_LOG_USER_AGENT, columnDefinition = TEXT)
    private String userAgent;

    @CreationTimestamp
    @Column(name = AUDIT_LOG_CREATED_AT, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = AUDIT_LOG, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AuditLogDetail> details = new ArrayList<>();
}
