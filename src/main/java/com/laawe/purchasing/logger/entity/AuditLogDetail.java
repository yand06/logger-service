package com.laawe.purchasing.logger.entity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

import static com.laawe.purchasing.logger.constant.AppConstant.*;

@Entity
@Table(name = TABLE_AUDIT_LOG_DETAIL, schema = PUBLIC)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = AUDIT_LOG_DETAIL_ID)
    private Long id;

    @UuidGenerator
    @Column(name = AUDIT_LOG_DETAIL_IDF, nullable = false, unique = true, updatable = false)
    private UUID idf;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = AUDIT_LOG_DETAIL_AUDIT_LOG_ID)
    private AuditLog auditLog;

    @Column(name = AUDIT_LOG_DETAIL_FIELD_NAME, length = 150)
    private String fieldName;

    @Column(name = AUDIT_LOG_DETAIL_OLD_VALUE, columnDefinition = TEXT)
    private String oldValue;

    @Column(name = AUDIT_LOG_DETAIL_NEW_VALUE, columnDefinition = TEXT)
    private String newValue;
}
