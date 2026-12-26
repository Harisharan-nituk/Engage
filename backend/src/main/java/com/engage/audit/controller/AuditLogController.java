package com.engage.audit.controller;

import com.engage.audit.document.AuditLogDocument;
import com.engage.audit.dto.AuditLogResponse;
import com.engage.audit.repository.AuditLogRepository;
import com.engage.common.api.ApiResponse;
import com.engage.common.api.PageResponse;
import com.engage.common.tenant.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Audit")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('audit:read')")
    @Operation(summary = "List audit logs for the current organization")
    public ApiResponse<PageResponse<AuditLogResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<AuditLogDocument> result = auditLogRepository.findByTenantId(
                TenantContext.requireTenantId(),
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        PageResponse<AuditLogResponse> body = PageResponse.of(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
        return ApiResponse.ok("Audit logs loaded", body);
    }

    private AuditLogResponse toResponse(AuditLogDocument document) {
        return new AuditLogResponse(
                document.getId(),
                document.getActorUserId(),
                document.getAction(),
                document.getResourceType(),
                document.getResourceId(),
                document.getMetadata(),
                document.getCreatedAt()
        );
    }
}
