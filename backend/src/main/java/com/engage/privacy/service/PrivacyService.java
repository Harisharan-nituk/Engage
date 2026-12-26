package com.engage.privacy.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.consent.repository.ConsentRepository;
import com.engage.consent.service.ConsentService;
import com.engage.customer.document.CustomerIdentityDocument;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.service.CustomerService;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.delivery.service.DeliveryService;
import com.engage.event.dto.EventResponse;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.privacy.dto.CustomerExportResponse;
import com.engage.segment.repository.SegmentMembershipRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PrivacyService {

    private final CustomerService customerService;
    private final CustomerProfileRepository profileRepository;
    private final CustomerIdentityRepository identityRepository;
    private final CustomerEventRepository eventRepository;
    private final ConsentService consentService;
    private final ConsentRepository consentRepository;
    private final DeliveryService deliveryService;
    private final DeliveryLogRepository deliveryLogRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final AuditService auditService;

    public PrivacyService(
            CustomerService customerService,
            CustomerProfileRepository profileRepository,
            CustomerIdentityRepository identityRepository,
            CustomerEventRepository eventRepository,
            ConsentService consentService,
            ConsentRepository consentRepository,
            DeliveryService deliveryService,
            DeliveryLogRepository deliveryLogRepository,
            SegmentMembershipRepository membershipRepository,
            AuditService auditService
    ) {
        this.customerService = customerService;
        this.profileRepository = profileRepository;
        this.identityRepository = identityRepository;
        this.eventRepository = eventRepository;
        this.consentService = consentService;
        this.consentRepository = consentRepository;
        this.deliveryService = deliveryService;
        this.deliveryLogRepository = deliveryLogRepository;
        this.membershipRepository = membershipRepository;
        this.auditService = auditService;
    }

    public CustomerExportResponse export(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        var profile = customerService.get(customerId);
        List<EventResponse> events = eventRepository.findByTenantIdAndCustomerId(tenantId, profile.customerId()).stream()
                .map(event -> new EventResponse(
                        event.getEventId(),
                        event.getCustomerId(),
                        event.getAnonymousId(),
                        event.getEventName(),
                        event.getOccurredAt(),
                        event.getProperties(),
                        event.getSource(),
                        event.getPlatform(),
                        event.getSessionId(),
                        event.getConflictId(),
                        event.getCreatedAt()
                ))
                .toList();
        return new CustomerExportResponse(
                profile,
                events,
                consentService.forCustomer(profile.customerId()),
                deliveryService.list(null, null, profile.customerId())
        );
    }

    public void erase(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        for (CustomerIdentityDocument identity : identityRepository.findByTenantIdAndCustomerId(tenantId, customerId)) {
            identityRepository.delete(identity);
        }
        consentRepository.findByTenantIdAndCustomerId(tenantId, customerId).forEach(consentRepository::delete);
        membershipRepository.deleteByTenantIdAndCustomerId(tenantId, customerId);
        for (var event : eventRepository.findByTenantIdAndCustomerId(tenantId, customerId)) {
            event.setProperties(Map.of());
            event.setAnonymousId(null);
            eventRepository.save(event);
        }
        deliveryLogRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId).forEach(log -> {
            log.setDestination(null);
            deliveryLogRepository.save(log);
        });
        profile.setEmail(null);
        profile.setPhone(null);
        profile.setExternalId(null);
        profile.setFirstName("erased");
        profile.setLastName(null);
        profile.setGender(null);
        profile.setDateOfBirth(null);
        profile.setCountry(null);
        profile.setCity(null);
        profile.setLanguage(null);
        profile.setPushToken(null);
        profile.setWebPushEndpoint(null);
        profile.setWebPushP256dh(null);
        profile.setWebPushAuth(null);
        profile.setCustomAttributes(new LinkedHashMap<>());
        profile.setStatus(ProfileStatus.DELETED);
        profile.setDeletedAt(Instant.now());
        profileRepository.save(profile);
        auditService.recordCurrent("CUSTOMER_ERASED", "customer", customerId, Map.of());
    }
}
