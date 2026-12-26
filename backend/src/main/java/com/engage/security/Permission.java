package com.engage.security;

public final class Permission {

    public static final String ORGANIZATION_READ = "organization:read";
    public static final String ORGANIZATION_MANAGE = "organization:manage";
    public static final String WORKSPACE_READ = "workspace:read";
    public static final String WORKSPACE_MANAGE = "workspace:manage";
    public static final String TEAM_READ = "team:read";
    public static final String TEAM_MANAGE = "team:manage";
    public static final String ROLE_READ = "role:read";
    public static final String ROLE_MANAGE = "role:manage";
    public static final String AUDIT_READ = "audit:read";
    public static final String CUSTOMERS_READ = "customers:read";
    public static final String CUSTOMERS_WRITE = "customers:write";
    public static final String EVENTS_READ = "events:read";
    public static final String EVENTS_WRITE = "events:write";
    public static final String SEGMENTS_READ = "segments:read";
    public static final String SEGMENTS_WRITE = "segments:write";
    public static final String CAMPAIGNS_READ = "campaigns:read";
    public static final String CAMPAIGNS_WRITE = "campaigns:write";
    public static final String CAMPAIGNS_PUBLISH = "campaigns:publish";
    public static final String CAMPAIGNS_APPROVE = "campaigns:approve";
    public static final String JOURNEYS_READ = "journeys:read";
    public static final String JOURNEYS_WRITE = "journeys:write";
    public static final String JOURNEYS_PUBLISH = "journeys:publish";
    public static final String CHANNELS_READ = "channels:read";
    public static final String CHANNELS_CONFIGURE = "channels:configure";
    public static final String ANALYTICS_READ = "analytics:read";
    public static final String APIKEYS_MANAGE = "apikeys:manage";
    public static final String CONSENT_MANAGE = "consent:manage";
    public static final String CONSENT_READ = "consent:read";
    public static final String TEMPLATES_READ = "templates:read";
    public static final String TEMPLATES_WRITE = "templates:write";
    public static final String PERSONALIZATION_READ = "personalization:read";
    public static final String TRANSACTIONAL_READ = "transactional:read";
    public static final String TRANSACTIONAL_WRITE = "transactional:write";
    public static final String CATALOG_READ = "catalog:read";
    public static final String CATALOG_WRITE = "catalog:write";
    public static final String WEBHOOKS_MANAGE = "webhooks:manage";
    public static final String SURVEYS_READ = "surveys:read";
    public static final String SURVEYS_WRITE = "surveys:write";

    private Permission() {
    }
}
