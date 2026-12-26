package com.engage.personalization.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.personalization.document.PlacementDocument;
import com.engage.personalization.dto.PlacementResponse;
import com.engage.personalization.repository.PlacementRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PlacementService {

    private final PlacementRepository placementRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final PersonalizationService personalizationService;
    private final AuditService auditService;

    public PlacementService(
            PlacementRepository placementRepository,
            SegmentMembershipRepository membershipRepository,
            PersonalizationService personalizationService,
            AuditService auditService
    ) {
        this.placementRepository = placementRepository;
        this.membershipRepository = membershipRepository;
        this.personalizationService = personalizationService;
        this.auditService = auditService;
    }

    public List<PlacementResponse> list() {
        return placementRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public PlacementResponse create(String name, String page, String segmentId, String body) {
        if (name == null || name.isBlank() || body == null || body.isBlank()) {
            throw ApiException.badRequest("Placement name and body are required");
        }
        PlacementDocument placement = new PlacementDocument();
        placement.setTenantId(TenantContext.requireTenantId());
        placement.setPlacementId("plc_" + UUID.randomUUID().toString().replace("-", ""));
        placement.setName(name.trim());
        placement.setPage(page == null || page.isBlank() ? "/" : page.trim());
        placement.setSegmentId(segmentId);
        placement.setBody(body.trim());
        placement.setEnabled(true);
        placement = placementRepository.save(placement);
        auditService.recordCurrent("PLACEMENT_CREATED", "placement", placement.getPlacementId(), Map.of("name", placement.getName()));
        return toResponse(placement);
    }

    public PlacementResponse preview(String placementId, String customerId) {
        String tenantId = TenantContext.requireTenantId();
        PlacementDocument placement = placementRepository.findByTenantIdAndPlacementId(tenantId, placementId)
                .orElseThrow(() -> ApiException.notFound("Placement not found"));
        return new PlacementResponse(
                placement.getPlacementId(),
                placement.getName(),
                placement.getPage(),
                placement.getSegmentId(),
                personalizationService.renderForCustomer(tenantId, customerId, null, placement.getBody()).body(),
                placement.isEnabled(),
                placement.getCreatedAt()
        );
    }

    public List<PlacementResponse> forCustomer(String customerId, String page) {
        String tenantId = TenantContext.requireTenantId();
        return placementRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .filter(PlacementDocument::isEnabled)
                .filter(placement -> page == null || page.isBlank() || page.equals(placement.getPage()))
                .filter(placement -> placement.getSegmentId() == null || placement.getSegmentId().isBlank()
                        || membershipRepository.findByTenantIdAndSegmentIdAndCustomerId(tenantId, placement.getSegmentId(), customerId).isPresent())
                .map(placement -> new PlacementResponse(
                        placement.getPlacementId(),
                        placement.getName(),
                        placement.getPage(),
                        placement.getSegmentId(),
                        personalizationService.renderForCustomer(tenantId, customerId, null, placement.getBody()).body(),
                        placement.isEnabled(),
                        placement.getCreatedAt()
                ))
                .toList();
    }

    private PlacementResponse toResponse(PlacementDocument placement) {
        return new PlacementResponse(
                placement.getPlacementId(),
                placement.getName(),
                placement.getPage(),
                placement.getSegmentId(),
                placement.getBody(),
                placement.isEnabled(),
                placement.getCreatedAt()
        );
    }
}
