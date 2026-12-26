package com.engage.customer.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.document.CustomAttributeDefinitionDocument;
import com.engage.customer.dto.CustomAttributeRequest;
import com.engage.customer.dto.CustomAttributeResponse;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CustomAttributeService {

    private static final Set<String> DATA_TYPES = Set.of("STRING", "NUMBER", "BOOLEAN", "DATE");

    private final CustomAttributeDefinitionRepository definitionRepository;
    private final AuditService auditService;

    public CustomAttributeService(
            CustomAttributeDefinitionRepository definitionRepository,
            AuditService auditService
    ) {
        this.definitionRepository = definitionRepository;
        this.auditService = auditService;
    }

    public List<CustomAttributeResponse> list() {
        return definitionRepository.findByTenantIdOrderByKeyAsc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public CustomAttributeResponse create(CustomAttributeRequest request) {
        String tenantId = TenantContext.requireTenantId();
        String dataType = request.dataType().trim().toUpperCase(Locale.ROOT);
        if (!DATA_TYPES.contains(dataType)) {
            throw ApiException.badRequest("dataType must be STRING, NUMBER, BOOLEAN, or DATE");
        }
        definitionRepository.findByTenantIdAndKey(tenantId, request.key()).ifPresent(existing -> {
            throw ApiException.conflict("A custom attribute with this key already exists");
        });
        CustomAttributeDefinitionDocument definition = new CustomAttributeDefinitionDocument();
        definition.setTenantId(tenantId);
        definition.setKey(request.key());
        definition.setLabel(request.label().trim());
        definition.setDataType(dataType);
        definition = definitionRepository.save(definition);
        auditService.recordCurrent("CUSTOM_ATTRIBUTE_CREATED", "custom_attribute", definition.getKey(), Map.of("dataType", dataType));
        return toResponse(definition);
    }

    public void validate(String tenantId, Map<String, Object> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> entry : attributes.entrySet()) {
            CustomAttributeDefinitionDocument definition = definitionRepository
                    .findByTenantIdAndKey(tenantId, entry.getKey())
                    .orElseThrow(() -> ApiException.badRequest("Unknown custom attribute: " + entry.getKey()));
            if (entry.getValue() == null) {
                continue;
            }
            if (!matchesType(definition.getDataType(), entry.getValue())) {
                throw ApiException.badRequest("Custom attribute " + entry.getKey() + " must be " + definition.getDataType());
            }
        }
    }

    private boolean matchesType(String dataType, Object value) {
        return switch (dataType) {
            case "STRING" -> value instanceof String;
            case "NUMBER" -> value instanceof Number;
            case "BOOLEAN" -> value instanceof Boolean;
            case "DATE" -> value instanceof String text && isIsoDate(text);
            default -> false;
        };
    }

    private boolean isIsoDate(String value) {
        try {
            LocalDate.parse(value);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private CustomAttributeResponse toResponse(CustomAttributeDefinitionDocument definition) {
        return new CustomAttributeResponse(
                definition.getKey(),
                definition.getLabel(),
                definition.getDataType(),
                definition.getCreatedAt()
        );
    }
}
