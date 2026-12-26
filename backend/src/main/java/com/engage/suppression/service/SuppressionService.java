package com.engage.suppression.service;

import com.engage.audit.service.AuditService;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.tenant.TenantContext;
import com.engage.suppression.document.SuppressionDocument;
import com.engage.suppression.dto.SaveSuppressionRequest;
import com.engage.suppression.dto.SuppressionResponse;
import com.engage.suppression.repository.SuppressionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SuppressionService {

    private final SuppressionRepository suppressionRepository;
    private final AuditService auditService;

    public SuppressionService(SuppressionRepository suppressionRepository, AuditService auditService) {
        this.suppressionRepository = suppressionRepository;
        this.auditService = auditService;
    }

    public List<SuppressionResponse> list() {
        return suppressionRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public SuppressionResponse save(SaveSuppressionRequest request) {
        String tenantId = TenantContext.requireTenantId();
        String destination = normalize(request.channel(), request.destination());
        SuppressionDocument document = suppressionRepository
                .findByTenantIdAndChannelAndDestination(tenantId, request.channel(), destination)
                .orElseGet(SuppressionDocument::new);
        document.setTenantId(tenantId);
        document.setChannel(request.channel());
        document.setDestination(destination);
        document.setReason(request.reason() == null || request.reason().isBlank() ? "manual" : request.reason().trim());
        document.setCustomerId(request.customerId());
        document = suppressionRepository.save(document);
        auditService.recordCurrent("SUPPRESSION_SAVED", "suppression", destination, Map.of("channel", request.channel().name()));
        return toResponse(document);
    }

    public boolean isSuppressed(String tenantId, CampaignChannel channel, String destination) {
        if (destination == null || destination.isBlank()) {
            return false;
        }
        return suppressionRepository.findByTenantIdAndChannelAndDestination(tenantId, channel, normalize(channel, destination)).isPresent();
    }

    private SuppressionResponse toResponse(SuppressionDocument document) {
        return new SuppressionResponse(
                document.getChannel(),
                document.getDestination(),
                document.getReason(),
                document.getCustomerId(),
                document.getCreatedAt()
        );
    }

    private String normalize(CampaignChannel channel, String destination) {
        String value = destination.trim();
        if (channel == CampaignChannel.EMAIL) {
            return value.toLowerCase(Locale.ROOT);
        }
        return value;
    }
}
