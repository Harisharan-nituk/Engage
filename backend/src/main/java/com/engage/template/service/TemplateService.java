package com.engage.template.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.template.document.MessageTemplateDocument;
import com.engage.template.dto.CreateTemplateRequest;
import com.engage.template.dto.TemplateResponse;
import com.engage.template.repository.MessageTemplateRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TemplateService {

    private final MessageTemplateRepository templateRepository;
    private final AuditService auditService;

    public TemplateService(MessageTemplateRepository templateRepository, AuditService auditService) {
        this.templateRepository = templateRepository;
        this.auditService = auditService;
    }

    public List<TemplateResponse> list() {
        return templateRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public TemplateResponse create(CreateTemplateRequest request) {
        MessageTemplateDocument template = new MessageTemplateDocument();
        template.setTenantId(TenantContext.requireTenantId());
        template.setTemplateId("tpl_" + UUID.randomUUID().toString().replace("-", ""));
        template.setName(request.name().trim());
        template.setChannel(request.channel());
        template.setSubject(blankToNull(request.subject()));
        template.setBody(request.body().trim());
        template.setCreatedByUserId(TenantContext.requireUserId());
        template = templateRepository.save(template);
        auditService.recordCurrent("TEMPLATE_CREATED", "template", template.getTemplateId(), Map.of("name", template.getName()));
        return toResponse(template);
    }

    public TemplateResponse get(String templateId) {
        return toResponse(require(templateId));
    }

    public MessageTemplateDocument require(String templateId) {
        return templateRepository.findByTenantIdAndTemplateId(TenantContext.requireTenantId(), templateId)
                .orElseThrow(() -> ApiException.notFound("Template not found"));
    }

    private TemplateResponse toResponse(MessageTemplateDocument template) {
        return new TemplateResponse(
                template.getTemplateId(),
                template.getName(),
                template.getChannel(),
                template.getSubject(),
                template.getBody(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
