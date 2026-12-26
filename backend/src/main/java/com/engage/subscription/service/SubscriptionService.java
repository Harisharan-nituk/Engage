package com.engage.subscription.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.subscription.document.SubscriptionGroupDocument;
import com.engage.subscription.document.SubscriptionMembershipDocument;
import com.engage.subscription.repository.SubscriptionGroupRepository;
import com.engage.subscription.repository.SubscriptionMembershipRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SubscriptionService {

    private final SubscriptionGroupRepository groupRepository;
    private final SubscriptionMembershipRepository membershipRepository;
    private final AuditService auditService;

    public SubscriptionService(
            SubscriptionGroupRepository groupRepository,
            SubscriptionMembershipRepository membershipRepository,
            AuditService auditService
    ) {
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.auditService = auditService;
    }

    public List<Map<String, Object>> list() {
        return groupRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toMap)
                .toList();
    }

    public Map<String, Object> create(String name, String channel) {
        if (name == null || name.isBlank()) {
            throw ApiException.badRequest("Subscription group name is required");
        }
        SubscriptionGroupDocument group = new SubscriptionGroupDocument();
        group.setTenantId(TenantContext.requireTenantId());
        group.setGroupId("sg_" + UUID.randomUUID().toString().replace("-", ""));
        group.setName(name.trim());
        group.setChannel(channel);
        group = groupRepository.save(group);
        auditService.recordCurrent("SUBSCRIPTION_GROUP_CREATED", "subscription_group", group.getGroupId(), Map.of("name", group.getName()));
        return toMap(group);
    }

    public Map<String, Object> setMembership(String groupId, String customerId, boolean subscribed) {
        String tenantId = TenantContext.requireTenantId();
        groupRepository.findByTenantIdAndGroupId(tenantId, groupId)
                .orElseThrow(() -> ApiException.notFound("Subscription group not found"));
        SubscriptionMembershipDocument membership = membershipRepository
                .findByTenantIdAndGroupIdAndCustomerId(tenantId, groupId, customerId)
                .orElseGet(SubscriptionMembershipDocument::new);
        membership.setTenantId(tenantId);
        membership.setGroupId(groupId);
        membership.setCustomerId(customerId);
        membership.setSubscribed(subscribed);
        membershipRepository.save(membership);
        return Map.of("groupId", groupId, "customerId", customerId, "subscribed", subscribed);
    }

    public boolean isUnsubscribed(String tenantId, String groupId, String customerId) {
        if (groupId == null || groupId.isBlank()) {
            return false;
        }
        return membershipRepository.findByTenantIdAndGroupIdAndCustomerId(tenantId, groupId, customerId)
                .map(membership -> !membership.isSubscribed())
                .orElse(false);
    }

    private Map<String, Object> toMap(SubscriptionGroupDocument group) {
        return Map.of(
                "groupId", group.getGroupId(),
                "name", group.getName(),
                "channel", group.getChannel() == null ? "" : group.getChannel(),
                "createdAt", group.getCreatedAt() == null ? "" : group.getCreatedAt().toString()
        );
    }
}
