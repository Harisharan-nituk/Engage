package com.engage.organization.service;

import com.engage.organization.enums.Role;
import com.engage.security.Permission;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class RolePermissionCatalog {

    private static final Map<Role, Set<String>> DEFAULTS = new EnumMap<>(Role.class);

    static {
        DEFAULTS.put(Role.ORGANIZATION_ADMIN, Set.of(
                Permission.ORGANIZATION_READ, Permission.ORGANIZATION_MANAGE,
                Permission.WORKSPACE_READ, Permission.WORKSPACE_MANAGE,
                Permission.TEAM_READ, Permission.TEAM_MANAGE,
                Permission.ROLE_READ, Permission.ROLE_MANAGE,
                Permission.AUDIT_READ,
                Permission.CUSTOMERS_READ, Permission.CUSTOMERS_WRITE,
                Permission.EVENTS_READ, Permission.EVENTS_WRITE,
                Permission.SEGMENTS_READ, Permission.SEGMENTS_WRITE,
                Permission.CAMPAIGNS_READ, Permission.CAMPAIGNS_WRITE, Permission.CAMPAIGNS_PUBLISH, Permission.CAMPAIGNS_APPROVE,
                Permission.JOURNEYS_READ, Permission.JOURNEYS_WRITE, Permission.JOURNEYS_PUBLISH,
                Permission.CHANNELS_READ, Permission.CHANNELS_CONFIGURE,
                Permission.ANALYTICS_READ,
                Permission.APIKEYS_MANAGE,
                Permission.CONSENT_MANAGE, Permission.CONSENT_READ,
                Permission.TEMPLATES_READ, Permission.TEMPLATES_WRITE,
                Permission.PERSONALIZATION_READ,
                Permission.TRANSACTIONAL_READ, Permission.TRANSACTIONAL_WRITE,
                Permission.CATALOG_READ, Permission.CATALOG_WRITE,
                Permission.WEBHOOKS_MANAGE, Permission.SURVEYS_READ, Permission.SURVEYS_WRITE
        ));
        DEFAULTS.put(Role.MARKETING_MANAGER, Set.of(
                Permission.ORGANIZATION_READ, Permission.WORKSPACE_READ, Permission.TEAM_READ, Permission.ROLE_READ,
                Permission.CUSTOMERS_READ, Permission.CUSTOMERS_WRITE, Permission.EVENTS_READ, Permission.EVENTS_WRITE,
                Permission.SEGMENTS_READ, Permission.SEGMENTS_WRITE,
                Permission.CAMPAIGNS_READ, Permission.CAMPAIGNS_WRITE, Permission.CAMPAIGNS_PUBLISH, Permission.CAMPAIGNS_APPROVE,
                Permission.JOURNEYS_READ, Permission.JOURNEYS_WRITE, Permission.JOURNEYS_PUBLISH,
                Permission.CHANNELS_READ,
                Permission.ANALYTICS_READ, Permission.CONSENT_MANAGE, Permission.CONSENT_READ,
                Permission.TEMPLATES_READ, Permission.TEMPLATES_WRITE,
                Permission.PERSONALIZATION_READ,
                Permission.TRANSACTIONAL_READ, Permission.TRANSACTIONAL_WRITE,
                Permission.CATALOG_READ, Permission.CATALOG_WRITE,
                Permission.SURVEYS_READ, Permission.SURVEYS_WRITE
        ));
        DEFAULTS.put(Role.CAMPAIGN_MANAGER, Set.of(
                Permission.ORGANIZATION_READ, Permission.WORKSPACE_READ,
                Permission.CUSTOMERS_READ, Permission.EVENTS_READ,
                Permission.SEGMENTS_READ,
                Permission.CAMPAIGNS_READ, Permission.CAMPAIGNS_WRITE,
                Permission.JOURNEYS_READ, Permission.JOURNEYS_WRITE,
                Permission.CHANNELS_READ,
                Permission.ANALYTICS_READ,
                Permission.TEMPLATES_READ, Permission.TEMPLATES_WRITE,
                Permission.PERSONALIZATION_READ,
                Permission.TRANSACTIONAL_READ, Permission.TRANSACTIONAL_WRITE,
                Permission.CATALOG_READ, Permission.CONSENT_READ,
                Permission.SURVEYS_READ, Permission.SURVEYS_WRITE
        ));
        DEFAULTS.put(Role.ANALYST, Set.of(
                Permission.ORGANIZATION_READ, Permission.WORKSPACE_READ,
                Permission.CUSTOMERS_READ, Permission.EVENTS_READ,
                Permission.SEGMENTS_READ, Permission.CAMPAIGNS_READ, Permission.JOURNEYS_READ,
                Permission.CHANNELS_READ,
                Permission.ANALYTICS_READ,
                Permission.TEMPLATES_READ, Permission.PERSONALIZATION_READ,
                Permission.TRANSACTIONAL_READ, Permission.CATALOG_READ, Permission.CONSENT_READ,
                Permission.SURVEYS_READ
        ));
        DEFAULTS.put(Role.DEVELOPER, Set.of(
                Permission.ORGANIZATION_READ, Permission.WORKSPACE_READ,
                Permission.CUSTOMERS_READ, Permission.EVENTS_READ, Permission.EVENTS_WRITE,
                Permission.CHANNELS_READ,
                Permission.APIKEYS_MANAGE, Permission.AUDIT_READ,
                Permission.CATALOG_READ, Permission.CATALOG_WRITE
        ));
        DEFAULTS.put(Role.VIEWER, Set.of(
                Permission.ORGANIZATION_READ, Permission.WORKSPACE_READ,
                Permission.CUSTOMERS_READ, Permission.EVENTS_READ,
                Permission.SEGMENTS_READ, Permission.CAMPAIGNS_READ, Permission.JOURNEYS_READ,
                Permission.CHANNELS_READ,
                Permission.ANALYTICS_READ,
                Permission.TEMPLATES_READ, Permission.PERSONALIZATION_READ,
                Permission.TRANSACTIONAL_READ, Permission.CATALOG_READ, Permission.CONSENT_READ,
                Permission.SURVEYS_READ
        ));
        DEFAULTS.put(Role.SUPER_ADMIN, Set.of(
                Permission.ORGANIZATION_READ, Permission.ORGANIZATION_MANAGE, Permission.AUDIT_READ
        ));
    }

    private RolePermissionCatalog() {
    }

    public static Set<String> defaultsFor(Role role) {
        return new LinkedHashSet<>(DEFAULTS.getOrDefault(role, Set.of()));
    }

    public static Set<Role> tenantRoles() {
        return Set.of(
                Role.ORGANIZATION_ADMIN,
                Role.MARKETING_MANAGER,
                Role.CAMPAIGN_MANAGER,
                Role.ANALYST,
                Role.DEVELOPER,
                Role.VIEWER
        );
    }
}
