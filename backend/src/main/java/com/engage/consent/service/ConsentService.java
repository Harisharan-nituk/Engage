package com.engage.consent.service;

import com.engage.audit.service.AuditService;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.consent.document.ConsentDocument;
import com.engage.consent.dto.ConsentResponse;
import com.engage.consent.dto.SaveConsentRequest;
import com.engage.consent.enums.ConsentStatus;
import com.engage.consent.repository.ConsentRepository;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ConsentService {

    private final ConsentRepository consentRepository;
    private final CustomerProfileRepository profileRepository;
    private final AuditService auditService;

    public ConsentService(
            ConsentRepository consentRepository,
            CustomerProfileRepository profileRepository,
            AuditService auditService
    ) {
        this.consentRepository = consentRepository;
        this.profileRepository = profileRepository;
        this.auditService = auditService;
    }

    public List<ConsentResponse> list() {
        return consentRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ConsentResponse> forCustomer(String customerId) {
        return consentRepository.findByTenantIdAndCustomerId(TenantContext.requireTenantId(), customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    public ConsentResponse save(SaveConsentRequest request) {
        String tenantId = TenantContext.requireTenantId();
        profileRepository.findByTenantIdAndCustomerId(tenantId, request.customerId())
                .filter(profile -> profile.getStatus() == ProfileStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        ConsentDocument consent = consentRepository
                .findByTenantIdAndCustomerIdAndChannel(tenantId, request.customerId(), request.channel())
                .orElseGet(ConsentDocument::new);
        consent.setTenantId(tenantId);
        consent.setCustomerId(request.customerId());
        consent.setChannel(request.channel());
        consent.setStatus(request.status());
        consent.setUpdatedByUserId(TenantContext.requireUserId());
        consent = consentRepository.save(consent);
        auditService.recordCurrent("CONSENT_UPDATED", "consent", request.customerId(), Map.of(
                "channel", request.channel().name(),
                "status", request.status().name()
        ));
        return toResponse(consent);
    }

    public boolean isOptedOut(String tenantId, String customerId, CampaignChannel channel) {
        return consentRepository.findByTenantIdAndCustomerIdAndChannel(tenantId, customerId, channel)
                .map(consent -> consent.getStatus() == ConsentStatus.OPTED_OUT)
                .orElse(false);
    }

    public void optOut(String tenantId, String customerId, CampaignChannel channel) {
        saveStatus(tenantId, customerId, channel, ConsentStatus.OPTED_OUT);
    }

    public void optIn(String tenantId, String customerId, CampaignChannel channel) {
        saveStatus(tenantId, customerId, channel, ConsentStatus.OPTED_IN);
    }

    private void saveStatus(String tenantId, String customerId, CampaignChannel channel, ConsentStatus status) {
        ConsentDocument consent = consentRepository
                .findByTenantIdAndCustomerIdAndChannel(tenantId, customerId, channel)
                .orElseGet(ConsentDocument::new);
        consent.setTenantId(tenantId);
        consent.setCustomerId(customerId);
        consent.setChannel(channel);
        consent.setStatus(status);
        consentRepository.save(consent);
    }

    private ConsentResponse toResponse(ConsentDocument consent) {
        return new ConsentResponse(consent.getCustomerId(), consent.getChannel(), consent.getStatus(), consent.getUpdatedAt());
    }
}
