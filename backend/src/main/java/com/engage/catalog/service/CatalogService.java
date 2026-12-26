package com.engage.catalog.service;

import com.engage.audit.service.AuditService;
import com.engage.catalog.document.CatalogItemDocument;
import com.engage.catalog.dto.CatalogItemResponse;
import com.engage.catalog.dto.CreateCatalogItemRequest;
import com.engage.catalog.dto.RankedRecommendationResponse;
import com.engage.catalog.repository.CatalogItemRepository;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class CatalogService {

    private final CatalogItemRepository catalogItemRepository;
    private final CustomerEventRepository eventRepository;
    private final CustomerProfileRepository profileRepository;
    private final AuditService auditService;

    public CatalogService(
            CatalogItemRepository catalogItemRepository,
            CustomerEventRepository eventRepository,
            CustomerProfileRepository profileRepository,
            AuditService auditService
    ) {
        this.catalogItemRepository = catalogItemRepository;
        this.eventRepository = eventRepository;
        this.profileRepository = profileRepository;
        this.auditService = auditService;
    }

    public List<CatalogItemResponse> list() {
        return catalogItemRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public CatalogItemResponse create(CreateCatalogItemRequest request) {
        String tenantId = TenantContext.requireTenantId();
        String sku = request.sku().trim();
        if (catalogItemRepository.findByTenantIdAndSku(tenantId, sku).isPresent()) {
            throw ApiException.conflict("A catalog item with this SKU already exists");
        }
        CatalogItemDocument item = new CatalogItemDocument();
        item.setTenantId(tenantId);
        item.setItemId("itm_" + UUID.randomUUID().toString().replace("-", ""));
        item.setSku(sku);
        item.setName(request.name().trim());
        item.setCategory(blankToNull(request.category()));
        item.setPrice(request.price());
        item.setAvailable(request.available() == null || request.available());
        item = catalogItemRepository.save(item);
        auditService.recordCurrent("CATALOG_ITEM_CREATED", "catalog", item.getItemId(), Map.of("sku", item.getSku()));
        return toResponse(item);
    }

    public List<CatalogItemResponse> recommendations(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        profileRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .filter(profile -> profile.getStatus() == ProfileStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        Set<String> viewed = new HashSet<>();
        Set<String> categories = new HashSet<>();
        for (CustomerEventDocument event : eventRepository.findByTenantIdAndCustomerId(tenantId, customerId)) {
            String sku = property(event, "sku");
            String itemId = property(event, "itemId");
            String productId = property(event, "productId");
            CatalogItemDocument matched = null;
            if (sku != null) {
                matched = catalogItemRepository.findByTenantIdAndSku(tenantId, sku).orElse(null);
            }
            if (matched == null && itemId != null) {
                matched = catalogItemRepository.findByTenantIdAndItemId(tenantId, itemId).orElse(null);
            }
            if (matched == null && productId != null) {
                matched = catalogItemRepository.findByTenantIdAndSku(tenantId, productId)
                        .or(() -> catalogItemRepository.findByTenantIdAndItemId(tenantId, productId))
                        .orElse(null);
            }
            if (matched != null) {
                viewed.add(matched.getItemId());
                if (matched.getCategory() != null) {
                    categories.add(matched.getCategory());
                }
            }
        }
        if (categories.isEmpty()) {
            return List.of();
        }
        return catalogItemRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId).stream()
                .filter(CatalogItemDocument::isAvailable)
                .filter(item -> item.getCategory() != null && categories.contains(item.getCategory()))
                .filter(item -> !viewed.contains(item.getItemId()))
                .map(this::toResponse)
                .toList();
    }

    public List<RankedRecommendationResponse> rankedRecommendations(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        profileRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .filter(profile -> profile.getStatus() == ProfileStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        Map<String, CatalogItemDocument> itemsByKey = new HashMap<>();
        for (CatalogItemDocument item : catalogItemRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId)) {
            itemsByKey.put(item.getItemId(), item);
            itemsByKey.put(item.getSku(), item);
        }
        Map<String, Set<String>> itemsByCustomer = new HashMap<>();
        Map<String, Integer> popularity = new HashMap<>();
        Set<String> customerItems = new HashSet<>();
        for (CustomerEventDocument event : eventRepository.findByTenantId(tenantId)) {
            CatalogItemDocument matched = matchItem(event, itemsByKey);
            if (matched == null || event.getCustomerId() == null) {
                continue;
            }
            itemsByCustomer.computeIfAbsent(event.getCustomerId(), key -> new HashSet<>()).add(matched.getItemId());
            popularity.merge(matched.getItemId(), 1, Integer::sum);
            if (customerId.equals(event.getCustomerId())) {
                customerItems.add(matched.getItemId());
            }
        }
        Map<String, Double> scores = new HashMap<>();
        Map<String, String> reasons = new HashMap<>();
        if (!customerItems.isEmpty()) {
            for (Map.Entry<String, Set<String>> entry : itemsByCustomer.entrySet()) {
                if (customerId.equals(entry.getKey())) {
                    continue;
                }
                Set<String> other = entry.getValue();
                boolean overlap = other.stream().anyMatch(customerItems::contains);
                if (!overlap) {
                    continue;
                }
                for (String itemId : other) {
                    if (customerItems.contains(itemId)) {
                        continue;
                    }
                    scores.merge(itemId, 1.0, Double::sum);
                    reasons.putIfAbsent(itemId, "Customers who interacted with the same stored catalog items also interacted with this item");
                }
            }
        }
        if (scores.isEmpty()) {
            for (Map.Entry<String, Integer> entry : popularity.entrySet()) {
                if (customerItems.contains(entry.getKey())) {
                    continue;
                }
                scores.put(entry.getKey(), entry.getValue().doubleValue());
                reasons.put(entry.getKey(), "Ranked by stored catalog interaction counts");
            }
        }
        List<RankedRecommendationResponse> ranked = new ArrayList<>();
        scores.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> {
                    CatalogItemDocument item = itemsByKey.get(entry.getKey());
                    if (item == null || !item.isAvailable()) {
                        return;
                    }
                    ranked.add(new RankedRecommendationResponse(
                            item.getItemId(),
                            item.getSku(),
                            item.getName(),
                            item.getCategory(),
                            item.getPrice(),
                            item.isAvailable(),
                            entry.getValue(),
                            customerItems.isEmpty() ? "POPULARITY" : "COLLABORATIVE",
                            reasons.get(entry.getKey())
                    ));
                });
        return ranked;
    }

    public List<CatalogItemResponse> similar(String sku) {
        String tenantId = TenantContext.requireTenantId();
        CatalogItemDocument source = catalogItemRepository.findByTenantIdAndSku(tenantId, sku)
                .or(() -> catalogItemRepository.findByTenantIdAndItemId(tenantId, sku))
                .orElseThrow(() -> ApiException.notFound("Catalog item not found"));
        return catalogItemRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId).stream()
                .filter(CatalogItemDocument::isAvailable)
                .filter(item -> !item.getItemId().equals(source.getItemId()))
                .filter(item -> source.getCategory() != null && source.getCategory().equals(item.getCategory()))
                .map(this::toResponse)
                .toList();
    }

    public List<RankedRecommendationResponse> frequentlyBoughtTogether(String sku) {
        String tenantId = TenantContext.requireTenantId();
        CatalogItemDocument source = catalogItemRepository.findByTenantIdAndSku(tenantId, sku)
                .or(() -> catalogItemRepository.findByTenantIdAndItemId(tenantId, sku))
                .orElseThrow(() -> ApiException.notFound("Catalog item not found"));
        Map<String, CatalogItemDocument> itemsByKey = new HashMap<>();
        for (CatalogItemDocument item : catalogItemRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId)) {
            itemsByKey.put(item.getItemId(), item);
            itemsByKey.put(item.getSku(), item);
        }
        Map<String, Set<String>> purchases = new HashMap<>();
        for (CustomerEventDocument event : eventRepository.findByTenantId(tenantId)) {
            CatalogItemDocument matched = matchItem(event, itemsByKey);
            if (matched == null || event.getCustomerId() == null) {
                continue;
            }
            purchases.computeIfAbsent(event.getCustomerId(), key -> new HashSet<>()).add(matched.getItemId());
        }
        Map<String, Integer> counts = new HashMap<>();
        for (Set<String> items : purchases.values()) {
            if (!items.contains(source.getItemId())) {
                continue;
            }
            for (String itemId : items) {
                if (!itemId.equals(source.getItemId())) {
                    counts.merge(itemId, 1, Integer::sum);
                }
            }
        }
        List<RankedRecommendationResponse> ranked = new ArrayList<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> {
                    CatalogItemDocument item = itemsByKey.get(entry.getKey());
                    if (item == null || !item.isAvailable()) {
                        return;
                    }
                    ranked.add(new RankedRecommendationResponse(
                            item.getItemId(),
                            item.getSku(),
                            item.getName(),
                            item.getCategory(),
                            item.getPrice(),
                            item.isAvailable(),
                            entry.getValue(),
                            "FREQUENTLY_BOUGHT_TOGETHER",
                            "Customers with a stored interaction for this item also interacted with the recommended item"
                    ));
                });
        return ranked;
    }

    private CatalogItemDocument matchItem(CustomerEventDocument event, Map<String, CatalogItemDocument> itemsByKey) {
        String sku = property(event, "sku");
        String itemId = property(event, "itemId");
        String productId = property(event, "productId");
        if (sku != null && itemsByKey.get(sku) != null) {
            return itemsByKey.get(sku);
        }
        if (itemId != null && itemsByKey.get(itemId) != null) {
            return itemsByKey.get(itemId);
        }
        if (productId != null) {
            return itemsByKey.get(productId);
        }
        return null;
    }

    private String property(CustomerEventDocument event, String key) {
        if (event.getProperties() == null || event.getProperties().get(key) == null) {
            return null;
        }
        String value = String.valueOf(event.getProperties().get(key)).trim();
        return value.isBlank() ? null : value;
    }

    private CatalogItemResponse toResponse(CatalogItemDocument item) {
        return new CatalogItemResponse(
                item.getItemId(),
                item.getSku(),
                item.getName(),
                item.getCategory(),
                item.getPrice(),
                item.isAvailable(),
                item.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
