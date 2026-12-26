package com.engage.common.tenant;

public final class TenantContext {

    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> WORKSPACE_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(String tenantId, String userId, String workspaceId) {
        TENANT_ID.set(tenantId);
        USER_ID.set(userId);
        WORKSPACE_ID.set(workspaceId);
    }

    public static String requireTenantId() {
        String tenantId = TENANT_ID.get();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Tenant context is missing");
        }
        return tenantId;
    }

    public static String requireUserId() {
        String userId = USER_ID.get();
        if (userId == null || userId.isBlank()) {
            throw new IllegalStateException("User context is missing");
        }
        return userId;
    }

    public static String workspaceId() {
        return WORKSPACE_ID.get();
    }

    public static String tenantIdOrNull() {
        return TENANT_ID.get();
    }

    public static String userIdOrNull() {
        return USER_ID.get();
    }

    public static void clear() {
        TENANT_ID.remove();
        USER_ID.remove();
        WORKSPACE_ID.remove();
    }
}
