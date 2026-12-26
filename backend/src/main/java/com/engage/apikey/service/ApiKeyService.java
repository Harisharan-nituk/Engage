package com.engage.apikey.service;

import com.engage.apikey.document.ApiKeyDocument;
import com.engage.apikey.dto.ApiKeyResponse;
import com.engage.apikey.dto.CreateApiKeyRequest;
import com.engage.apikey.repository.ApiKeyRepository;
import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.document.WorkspaceDocument;
import com.engage.organization.enums.OrganizationStatus;
import com.engage.organization.enums.Role;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.security.AuthenticatedUser;
import com.engage.security.Permission;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ApiKeyService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ApiKeyRepository apiKeyRepository;
    private final OrganizationRepository organizationRepository;
    private final WorkspaceRepository workspaceRepository;
    private final AuditService auditService;

    public ApiKeyService(
            ApiKeyRepository apiKeyRepository,
            OrganizationRepository organizationRepository,
            WorkspaceRepository workspaceRepository,
            AuditService auditService
    ) {
        this.apiKeyRepository = apiKeyRepository;
        this.organizationRepository = organizationRepository;
        this.workspaceRepository = workspaceRepository;
        this.auditService = auditService;
    }

    public List<ApiKeyResponse> list() {
        return apiKeyRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(key -> toResponse(key, null))
                .toList();
    }

    public ApiKeyResponse create(CreateApiKeyRequest request) {
        String secret = "eng_" + randomHex(32);
        ApiKeyDocument key = new ApiKeyDocument();
        key.setTenantId(TenantContext.requireTenantId());
        key.setKeyId("key_" + UUID.randomUUID().toString().replace("-", ""));
        key.setName(request.name().trim());
        key.setPrefix(secret.substring(0, 12));
        key.setKeyHash(hash(secret));
        key.setRevoked(false);
        key.setCreatedByUserId(TenantContext.requireUserId());
        key = apiKeyRepository.save(key);
        auditService.recordCurrent("API_KEY_CREATED", "api_key", key.getKeyId(), Map.of("name", key.getName()));
        return toResponse(key, secret);
    }

    public ApiKeyResponse revoke(String keyId) {
        ApiKeyDocument key = apiKeyRepository.findByTenantIdAndKeyId(TenantContext.requireTenantId(), keyId)
                .orElseThrow(() -> ApiException.notFound("API key not found"));
        key.setRevoked(true);
        key = apiKeyRepository.save(key);
        auditService.recordCurrent("API_KEY_REVOKED", "api_key", key.getKeyId(), Map.of());
        return toResponse(key, null);
    }

    public AuthenticatedUser authenticate(String secret) {
        if (secret == null || secret.isBlank()) {
            return null;
        }
        ApiKeyDocument key = apiKeyRepository.findByKeyHash(hash(secret.trim())).orElse(null);
        if (key == null || key.isRevoked()) {
            return null;
        }
        OrganizationDocument organization = organizationRepository.findById(key.getTenantId()).orElse(null);
        if (organization == null || organization.getStatus() != OrganizationStatus.ACTIVE) {
            return null;
        }
        String workspaceId = workspaceRepository.findByTenantIdAndDefaultWorkspaceTrue(key.getTenantId())
                .map(WorkspaceDocument::getId)
                .orElse(null);
        key.setLastUsedAt(Instant.now());
        apiKeyRepository.save(key);
        return new AuthenticatedUser(
                key.getKeyId(),
                key.getPrefix(),
                key.getTenantId(),
                workspaceId,
                Role.DEVELOPER,
                Set.of(
                        Permission.EVENTS_WRITE, Permission.EVENTS_READ,
                        Permission.CUSTOMERS_WRITE, Permission.CUSTOMERS_READ,
                        Permission.TRANSACTIONAL_WRITE, Permission.TRANSACTIONAL_READ
                )
        );
    }

    private ApiKeyResponse toResponse(ApiKeyDocument key, String secret) {
        return new ApiKeyResponse(
                key.getKeyId(),
                key.getName(),
                key.getPrefix(),
                key.isRevoked(),
                key.getLastUsedAt(),
                key.getCreatedAt(),
                secret
        );
    }

    private String hash(String secret) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is required", ex);
        }
    }

    private String randomHex(int bytes) {
        byte[] buffer = new byte[bytes];
        RANDOM.nextBytes(buffer);
        return HexFormat.of().formatHex(buffer);
    }
}
