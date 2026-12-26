package com.engage.coupon.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.coupon.document.CouponAssignmentDocument;
import com.engage.coupon.document.CouponPoolDocument;
import com.engage.coupon.repository.CouponAssignmentRepository;
import com.engage.coupon.repository.CouponPoolRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CouponService {

    private final CouponPoolRepository poolRepository;
    private final CouponAssignmentRepository assignmentRepository;
    private final AuditService auditService;

    public CouponService(
            CouponPoolRepository poolRepository,
            CouponAssignmentRepository assignmentRepository,
            AuditService auditService
    ) {
        this.poolRepository = poolRepository;
        this.assignmentRepository = assignmentRepository;
        this.auditService = auditService;
    }

    public List<Map<String, Object>> list() {
        return poolRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toView)
                .toList();
    }

    public Map<String, Object> create(String name, List<String> codes) {
        if (name == null || name.isBlank()) {
            throw ApiException.badRequest("Coupon pool name is required");
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        if (codes != null) {
            for (String code : codes) {
                if (code != null && !code.isBlank()) {
                    unique.add(code.trim());
                }
            }
        }
        if (unique.isEmpty()) {
            throw ApiException.badRequest("At least one coupon code is required");
        }
        CouponPoolDocument pool = new CouponPoolDocument();
        pool.setTenantId(TenantContext.requireTenantId());
        pool.setPoolId("cpn_" + UUID.randomUUID().toString().replace("-", ""));
        pool.setName(name.trim());
        pool.setRemainingCodes(new ArrayList<>(unique));
        pool.setAssignedCodes(new ArrayList<>());
        pool = poolRepository.save(pool);
        auditService.recordCurrent("COUPON_POOL_CREATED", "coupon_pool", pool.getPoolId(), Map.of("name", pool.getName()));
        return toView(pool);
    }

    public String assign(String tenantId, String poolId, String customerId, String campaignId) {
        if (poolId == null || poolId.isBlank() || customerId == null) {
            return null;
        }
        CouponAssignmentDocument existing = assignmentRepository
                .findByTenantIdAndPoolIdAndCustomerId(tenantId, poolId, customerId)
                .orElse(null);
        if (existing != null) {
            return existing.getCode();
        }
        CouponPoolDocument pool = poolRepository.findByTenantIdAndPoolId(tenantId, poolId).orElse(null);
        if (pool == null || pool.getRemainingCodes() == null || pool.getRemainingCodes().isEmpty()) {
            return null;
        }
        String code = pool.getRemainingCodes().removeFirst();
        pool.getAssignedCodes().add(code);
        poolRepository.save(pool);
        CouponAssignmentDocument assignment = new CouponAssignmentDocument();
        assignment.setTenantId(tenantId);
        assignment.setPoolId(poolId);
        assignment.setCustomerId(customerId);
        assignment.setCampaignId(campaignId);
        assignment.setCode(code);
        assignmentRepository.save(assignment);
        return code;
    }

    private Map<String, Object> toView(CouponPoolDocument pool) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("poolId", pool.getPoolId());
        view.put("name", pool.getName());
        view.put("remaining", pool.getRemainingCodes() == null ? 0 : pool.getRemainingCodes().size());
        view.put("assigned", pool.getAssignedCodes() == null ? 0 : pool.getAssignedCodes().size());
        view.put("createdAt", pool.getCreatedAt());
        return view;
    }
}
