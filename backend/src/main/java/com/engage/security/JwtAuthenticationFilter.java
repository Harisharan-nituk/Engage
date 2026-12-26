package com.engage.security;

import com.engage.auth.document.UserDocument;
import com.engage.auth.repository.UserRepository;
import com.engage.common.tenant.TenantContext;
import com.engage.organization.document.MembershipDocument;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.document.RoleDefinitionDocument;
import com.engage.organization.enums.MembershipStatus;
import com.engage.organization.enums.OrganizationStatus;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.service.RolePermissionCatalog;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final OrganizationRepository organizationRepository;
    private final RoleDefinitionRepository roleDefinitionRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository,
            MembershipRepository membershipRepository,
            OrganizationRepository organizationRepository,
            RoleDefinitionRepository roleDefinitionRepository
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.organizationRepository = organizationRepository;
        this.roleDefinitionRepository = roleDefinitionRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header != null && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
                authenticate(header.substring(7));
            }
            if (SecurityContextHolder.getContext().getAuthentication() != null
                    && SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof AuthenticatedUser principal) {
                OrganizationDocument organization = organizationRepository.findById(principal.getTenantId()).orElse(null);
                String clientKey = clientKey(request);
                if (organization != null && organization.getAllowedIps() != null && !organization.getAllowedIps().isEmpty()
                        && organization.getAllowedIps().stream().noneMatch(ip -> ip.equals(clientKey))) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"success\":false,\"message\":\"This IP address is not allowed\"}");
                    return;
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            MDC.remove("tenantId");
            MDC.remove("userId");
        }
    }

    private void authenticate(String token) {
        try {
            Claims claims = jwtService.parse(token);
            String userId = claims.getSubject();
            String tenantId = claims.get("tenantId", String.class);
            String workspaceId = claims.get("workspaceId", String.class);

            UserDocument user = userRepository.findById(userId).orElse(null);
            if (user == null || !"ACTIVE".equals(user.getStatus())) {
                return;
            }

            OrganizationDocument organization = organizationRepository.findById(tenantId).orElse(null);
            if (organization == null || organization.getStatus() != OrganizationStatus.ACTIVE) {
                return;
            }

            MembershipDocument membership = membershipRepository.findByTenantIdAndUserId(tenantId, userId).orElse(null);
            if (membership == null || membership.getStatus() != MembershipStatus.ACTIVE) {
                return;
            }

            Set<String> permissions = roleDefinitionRepository.findByTenantIdAndRole(tenantId, membership.getRole())
                    .map(RoleDefinitionDocument::getPermissions)
                    .orElseGet(() -> RolePermissionCatalog.defaultsFor(membership.getRole()));

            AuthenticatedUser principal = new AuthenticatedUser(
                    user.getId(),
                    user.getEmail(),
                    tenantId,
                    workspaceId,
                    membership.getRole(),
                    permissions
            );
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            TenantContext.set(tenantId, userId, workspaceId);
            MDC.put("tenantId", tenantId);
            MDC.put("userId", userId);
        } catch (JwtException | IllegalArgumentException ignored) {
            SecurityContextHolder.clearContext();
        }
    }

    private String clientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
