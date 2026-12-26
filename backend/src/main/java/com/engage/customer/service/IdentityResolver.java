package com.engage.customer.service;

import com.engage.customer.document.CustomerIdentityDocument;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.dto.UpsertCustomerRequest;
import com.engage.customer.enums.IdentityType;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Service
public class IdentityResolver {

    private final CustomerIdentityRepository identityRepository;
    private final CustomerProfileRepository profileRepository;

    public IdentityResolver(
            CustomerIdentityRepository identityRepository,
            CustomerProfileRepository profileRepository
    ) {
        this.identityRepository = identityRepository;
        this.profileRepository = profileRepository;
    }

    public Map<IdentityType, String> normalize(UpsertCustomerRequest request) {
        Map<IdentityType, String> identities = new EnumMap<>(IdentityType.class);
        put(identities, IdentityType.EXTERNAL_ID, IdentityNormalizer.externalId(request.externalId()));
        put(identities, IdentityType.EMAIL, IdentityNormalizer.email(request.email()));
        put(identities, IdentityType.PHONE, IdentityNormalizer.phone(request.phone()));
        put(identities, IdentityType.ANONYMOUS_ID, IdentityNormalizer.anonymousId(request.anonymousId()));
        return identities;
    }

    public Map<String, String> asStoredMap(Map<IdentityType, String> identities) {
        Map<String, String> stored = new LinkedHashMap<>();
        identities.forEach((type, value) -> stored.put(type.name(), value));
        return stored;
    }

    public Set<String> matchingCustomerIds(String tenantId, Map<IdentityType, String> identities) {
        Set<String> matches = new LinkedHashSet<>();
        identities.forEach((type, value) -> identityRepository.findByTenantIdAndTypeAndValue(tenantId, type, value)
                .map(CustomerIdentityDocument::getCustomerId)
                .map(customerId -> activeCustomerId(tenantId, customerId))
                .ifPresent(matches::add));
        return matches;
    }

    public String activeCustomerId(String tenantId, String customerId) {
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId).orElse(null);
        int hops = 0;
        while (profile != null && profile.getStatus() == ProfileStatus.MERGED && profile.getMergedIntoCustomerId() != null && hops < 8) {
            profile = profileRepository.findByTenantIdAndCustomerId(tenantId, profile.getMergedIntoCustomerId()).orElse(null);
            hops++;
        }
        if (profile == null || profile.getStatus() != ProfileStatus.ACTIVE) {
            return null;
        }
        return profile.getCustomerId();
    }

    private void put(Map<IdentityType, String> identities, IdentityType type, String value) {
        if (value != null) {
            identities.put(type, value);
        }
    }
}
