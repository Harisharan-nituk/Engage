package com.engage.audit.service;

import com.engage.audit.document.AuditLogDocument;
import com.engage.audit.repository.AuditLogRepository;
import com.engage.common.tenant.TenantContext;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(String tenantId, String actorUserId, String action, String resourceType, String resourceId, Map<String, Object> metadata) {
        AuditLogDocument log = new AuditLogDocument();
        log.setTenantId(tenantId);
        log.setActorUserId(actorUserId);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setMetadata(metadata);
        auditLogRepository.save(log);
    }

    public void recordCurrent(String action, String resourceType, String resourceId, Map<String, Object> metadata) {
        record(TenantContext.requireTenantId(), TenantContext.requireUserId(), action, resourceType, resourceId, metadata);
    }
}
