package com.engage.auth.service;

import com.engage.audit.service.AuditService;
import com.engage.auth.document.PasswordResetTokenDocument;
import com.engage.auth.document.RefreshTokenDocument;
import com.engage.auth.document.UserDocument;
import com.engage.auth.dto.AcceptInvitationRequest;
import com.engage.auth.dto.AuthResponse;
import com.engage.auth.dto.LoginRequest;
import com.engage.auth.dto.PasswordResetConfirmRequest;
import com.engage.auth.dto.PasswordResetRequest;
import com.engage.auth.dto.RefreshRequest;
import com.engage.auth.dto.RegisterRequest;
import com.engage.auth.repository.PasswordResetTokenRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.config.PublicProperties;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.service.DeliveryService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.common.util.Hashing;
import com.engage.common.util.Slugifier;
import com.engage.config.SecurityProperties;
import com.engage.organization.document.InvitationDocument;
import com.engage.organization.document.MembershipDocument;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.document.RoleDefinitionDocument;
import com.engage.organization.document.WorkspaceDocument;
import com.engage.organization.enums.InvitationStatus;
import com.engage.organization.enums.MembershipStatus;
import com.engage.organization.enums.OrganizationStatus;
import com.engage.organization.enums.Role;
import com.engage.organization.enums.WorkspaceEnvironment;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.organization.service.RolePermissionCatalog;
import com.engage.security.AuthenticatedUser;
import com.engage.security.JwtService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final WorkspaceRepository workspaceRepository;
    private final MembershipRepository membershipRepository;
    private final RoleDefinitionRepository roleDefinitionRepository;
    private final InvitationRepository invitationRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SecurityProperties securityProperties;
    private final AuditService auditService;
    private final LoginAttemptService loginAttemptService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final DeliveryService deliveryService;
    private final PublicProperties publicProperties;

    public AuthService(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            WorkspaceRepository workspaceRepository,
            MembershipRepository membershipRepository,
            RoleDefinitionRepository roleDefinitionRepository,
            InvitationRepository invitationRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            SecurityProperties securityProperties,
            AuditService auditService,
            LoginAttemptService loginAttemptService,
            PasswordResetTokenRepository passwordResetTokenRepository,
            DeliveryService deliveryService,
            PublicProperties publicProperties
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.roleDefinitionRepository = roleDefinitionRepository;
        this.invitationRepository = invitationRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.securityProperties = securityProperties;
        this.auditService = auditService;
        this.loginAttemptService = loginAttemptService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.deliveryService = deliveryService;
        this.publicProperties = publicProperties;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }

        UserDocument user = new UserDocument();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setStatus("ACTIVE");
        user = userRepository.save(user);

        OrganizationDocument organization = new OrganizationDocument();
        organization.setName(request.organizationName().trim());
        organization.setSlug(uniqueSlug(request.organizationName()));
        organization.setStatus(OrganizationStatus.ACTIVE);
        organization.setCampaignApprovalRequired(true);
        organization = organizationRepository.save(organization);
        organization.setTenantId(organization.getId());
        organization = organizationRepository.save(organization);

        seedRoles(organization.getId());

        WorkspaceDocument workspace = new WorkspaceDocument();
        workspace.setTenantId(organization.getId());
        workspace.setName("Default");
        workspace.setEnvironment(WorkspaceEnvironment.SANDBOX);
        workspace.setDefaultWorkspace(true);
        workspace = workspaceRepository.save(workspace);

        MembershipDocument membership = new MembershipDocument();
        membership.setTenantId(organization.getId());
        membership.setUserId(user.getId());
        membership.setRole(Role.ORGANIZATION_ADMIN);
        membership.setStatus(MembershipStatus.ACTIVE);
        membershipRepository.save(membership);

        auditService.record(organization.getId(), user.getId(), "ORGANIZATION_REGISTERED", "organization", organization.getId(),
                Map.of("email", email));

        return issueSession(user, organization, workspace, membership);
    }

    public AuthResponse login(LoginRequest request, String clientKey) {
        loginAttemptService.check(clientKey);
        String email = normalizeEmail(request.email());
        UserDocument user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !"ACTIVE".equals(user.getStatus()) || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(clientKey);
            throw ApiException.unauthorized("Invalid email or password");
        }

        List<MembershipDocument> memberships = membershipRepository.findByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE);
        if (memberships.isEmpty()) {
            throw ApiException.forbidden("This account has no active organization membership");
        }

        MembershipDocument membership = selectMembership(memberships, request.organizationId());
        OrganizationDocument organization = organizationRepository.findById(membership.getTenantId())
                .orElseThrow(() -> ApiException.forbidden("Organization is unavailable"));
        if (organization.getStatus() != OrganizationStatus.ACTIVE) {
            throw ApiException.forbidden("Organization is suspended");
        }
        if (!ipAllowed(organization, clientKey)) {
            throw ApiException.forbidden("This IP address is not allowed");
        }
        if (user.isTotpEnabled()) {
            if (request.totpCode() == null || request.totpCode().isBlank()) {
                throw ApiException.unauthorized("Authenticator code required");
            }
            if (!Totp.verify(user.getTotpSecret(), request.totpCode().trim())) {
                loginAttemptService.recordFailure(clientKey);
                throw ApiException.unauthorized("Invalid authenticator code");
            }
        }
        WorkspaceDocument workspace = workspaceRepository.findByTenantIdAndDefaultWorkspaceTrue(organization.getId())
                .orElseGet(() -> workspaceRepository.findByTenantIdOrderByCreatedAtAsc(organization.getId()).stream().findFirst()
                        .orElseThrow(() -> ApiException.badRequest("Organization has no workspace")));

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        loginAttemptService.reset(clientKey);
        auditService.record(organization.getId(), user.getId(), "USER_LOGIN", "user", user.getId(), Map.of());
        return issueSession(user, organization, workspace, membership);
    }

    public AuthResponse refresh(RefreshRequest request) {
        RefreshTokenDocument stored = refreshTokenRepository.findByTokenHash(Hashing.sha256(request.refreshToken()))
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid"));
        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("Refresh token is invalid");
        }
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        UserDocument user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid"));
        MembershipDocument membership = membershipRepository.findByTenantIdAndUserId(stored.getTenantId(), stored.getUserId())
                .filter(item -> item.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid"));
        OrganizationDocument organization = organizationRepository.findById(stored.getTenantId())
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid"));
        WorkspaceDocument workspace = workspaceRepository.findByIdAndTenantId(stored.getWorkspaceId(), stored.getTenantId())
                .orElseThrow(() -> ApiException.unauthorized("Refresh token is invalid"));
        return issueSession(user, organization, workspace, membership);
    }

    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(Hashing.sha256(refreshToken)).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            auditService.record(token.getTenantId(), token.getUserId(), "USER_LOGOUT", "user", token.getUserId(), Map.of());
        });
    }

    public Map<String, Object> setupTotp() {
        AuthenticatedUser principal = currentUser();
        UserDocument user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        String secret = Totp.newSecret();
        user.setTotpSecret(secret);
        user.setTotpEnabled(false);
        userRepository.save(user);
        return Map.of("secret", secret, "enabled", false);
    }

    public Map<String, Object> enableTotp(String code) {
        AuthenticatedUser principal = currentUser();
        UserDocument user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        if (user.getTotpSecret() == null || !Totp.verify(user.getTotpSecret(), code)) {
            throw ApiException.badRequest("Authenticator code is invalid");
        }
        user.setTotpEnabled(true);
        userRepository.save(user);
        auditService.recordCurrent("TOTP_ENABLED", "user", user.getId(), Map.of());
        return Map.of("enabled", true);
    }

    public AuthResponse me() {
        AuthenticatedUser principal = currentUser();
        UserDocument user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        OrganizationDocument organization = organizationRepository.findById(principal.getTenantId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        WorkspaceDocument workspace = workspaceRepository.findByIdAndTenantId(principal.getWorkspaceId(), principal.getTenantId())
                .orElseThrow(() -> ApiException.notFound("Workspace not found"));
        MembershipDocument membership = membershipRepository.findByTenantIdAndUserId(principal.getTenantId(), principal.getUserId())
                .orElseThrow(() -> ApiException.forbidden("Membership not found"));
        return toAuthResponse(null, null, user, organization, workspace, membership);
    }

    public AuthResponse switchWorkspace(String workspaceId) {
        AuthenticatedUser principal = currentUser();
        WorkspaceDocument workspace = workspaceRepository.findByIdAndTenantId(workspaceId, principal.getTenantId())
                .orElseThrow(() -> ApiException.notFound("Workspace not found"));
        UserDocument user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Authentication required"));
        OrganizationDocument organization = organizationRepository.findById(principal.getTenantId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        MembershipDocument membership = membershipRepository.findByTenantIdAndUserId(principal.getTenantId(), principal.getUserId())
                .orElseThrow(() -> ApiException.forbidden("Membership not found"));
        auditService.recordCurrent("WORKSPACE_SWITCHED", "workspace", workspace.getId(), Map.of("name", workspace.getName()));
        return issueSession(user, organization, workspace, membership);
    }

    public void requestPasswordReset(PasswordResetRequest request) {
        String email = normalizeEmail(request.email());
        UserDocument user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            return;
        }
        List<MembershipDocument> memberships = membershipRepository.findByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE);
        if (memberships.isEmpty()) {
            return;
        }
        MembershipDocument membership = memberships.getFirst();
        for (PasswordResetTokenDocument existing : passwordResetTokenRepository.findByUserIdAndUsedFalse(user.getId())) {
            existing.setUsed(true);
            passwordResetTokenRepository.save(existing);
        }
        String rawToken = Hashing.randomToken();
        PasswordResetTokenDocument token = new PasswordResetTokenDocument();
        token.setUserId(user.getId());
        token.setTenantId(membership.getTenantId());
        token.setTokenHash(Hashing.sha256(rawToken));
        token.setExpiresAt(Instant.now().plusSeconds(3600));
        token.setUsed(false);
        token.setEmailSent(false);
        token = passwordResetTokenRepository.save(token);

        String appBase = publicProperties.appBaseUrl() == null || publicProperties.appBaseUrl().isBlank()
                ? "http://localhost:5173"
                : publicProperties.appBaseUrl().replaceAll("/$", "");
        DeliveryResult delivery = deliveryService.deliverToAddress(
                membership.getTenantId(),
                CampaignChannel.EMAIL,
                email,
                "Reset your Engage password",
                "Use this link to choose a new password: " + appBase + "/reset-password?token=" + rawToken,
                DeliverySourceType.PASSWORD_RESET,
                token.getId()
        );
        token.setEmailSent(delivery.status() == DeliveryStatus.SENT);
        passwordResetTokenRepository.save(token);
        auditService.record(membership.getTenantId(), user.getId(), "PASSWORD_RESET_REQUESTED", "user", user.getId(),
                Map.of("emailSent", token.isEmailSent()));
    }

    public void confirmPasswordReset(PasswordResetConfirmRequest request) {
        PasswordResetTokenDocument token = passwordResetTokenRepository.findByTokenHash(Hashing.sha256(request.token()))
                .orElseThrow(() -> ApiException.badRequest("Password reset token is invalid"));
        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("Password reset token is invalid");
        }
        UserDocument user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> ApiException.badRequest("Password reset token is invalid"));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        token.setUsed(true);
        passwordResetTokenRepository.save(token);
        refreshTokenRepository.findByUserId(user.getId()).forEach(refresh -> {
            refresh.setRevoked(true);
            refreshTokenRepository.save(refresh);
        });
        auditService.record(token.getTenantId(), user.getId(), "PASSWORD_RESET_COMPLETED", "user", user.getId(), Map.of());
    }

    public AuthResponse acceptInvitation(AcceptInvitationRequest request) {
        InvitationDocument invitation = invitationRepository.findByTokenHash(Hashing.sha256(request.token()))
                .orElseThrow(() -> ApiException.badRequest("Invitation is invalid"));
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw ApiException.badRequest("Invitation is no longer pending");
        }
        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            invitation.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw ApiException.badRequest("Invitation has expired");
        }

        UserDocument user = userRepository.findByEmail(invitation.getEmail()).orElse(null);
        if (user == null) {
            if (request.firstName() == null || request.firstName().isBlank() || request.lastName() == null || request.lastName().isBlank()) {
                throw ApiException.badRequest("First name and last name are required for a new account");
            }
            user = new UserDocument();
            user.setEmail(invitation.getEmail());
            user.setFirstName(request.firstName().trim());
            user.setLastName(request.lastName().trim());
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user.setStatus("ACTIVE");
            user = userRepository.save(user);
        } else if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid password for the invited account");
        }

        if (membershipRepository.findByTenantIdAndUserId(invitation.getTenantId(), user.getId()).isPresent()) {
            throw ApiException.conflict("This user is already a member of the organization");
        }

        MembershipDocument membership = new MembershipDocument();
        membership.setTenantId(invitation.getTenantId());
        membership.setUserId(user.getId());
        membership.setRole(invitation.getRole());
        membership.setStatus(MembershipStatus.ACTIVE);
        membershipRepository.save(membership);

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitationRepository.save(invitation);

        OrganizationDocument organization = organizationRepository.findById(invitation.getTenantId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        WorkspaceDocument workspace = workspaceRepository.findByTenantIdAndDefaultWorkspaceTrue(organization.getId())
                .orElseThrow(() -> ApiException.badRequest("Organization has no workspace"));

        auditService.record(organization.getId(), user.getId(), "INVITATION_ACCEPTED", "invitation", invitation.getId(),
                Map.of("email", invitation.getEmail(), "role", invitation.getRole().name()));
        return issueSession(user, organization, workspace, membership);
    }

    private AuthResponse issueSession(
            UserDocument user,
            OrganizationDocument organization,
            WorkspaceDocument workspace,
            MembershipDocument membership
    ) {
        String accessToken = jwtService.createAccessToken(
                user.getId(),
                user.getEmail(),
                organization.getId(),
                workspace.getId(),
                membership.getRole().name()
        );
        String refreshToken = Hashing.randomToken();
        RefreshTokenDocument stored = new RefreshTokenDocument();
        stored.setUserId(user.getId());
        stored.setTenantId(organization.getId());
        stored.setWorkspaceId(workspace.getId());
        stored.setTokenHash(Hashing.sha256(refreshToken));
        stored.setExpiresAt(Instant.now().plusSeconds(securityProperties.refreshTokenDays() * 24 * 60 * 60));
        stored.setRevoked(false);
        refreshTokenRepository.save(stored);
        return toAuthResponse(accessToken, refreshToken, user, organization, workspace, membership);
    }

    private AuthResponse toAuthResponse(
            String accessToken,
            String refreshToken,
            UserDocument user,
            OrganizationDocument organization,
            WorkspaceDocument workspace,
            MembershipDocument membership
    ) {
        Set<String> permissions = roleDefinitionRepository.findByTenantIdAndRole(organization.getId(), membership.getRole())
                .map(RoleDefinitionDocument::getPermissions)
                .orElseGet(() -> RolePermissionCatalog.defaultsFor(membership.getRole()));
        List<AuthResponse.MembershipSummary> memberships = membershipRepository
                .findByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE)
                .stream()
                .map(item -> {
                    String name = organizationRepository.findById(item.getTenantId())
                            .map(OrganizationDocument::getName)
                            .orElse("Unknown organization");
                    return new AuthResponse.MembershipSummary(item.getTenantId(), name, item.getRole());
                })
                .toList();
        return new AuthResponse(
                accessToken,
                refreshToken,
                accessToken == null ? 0 : jwtService.accessTokenExpiresInSeconds(),
                new AuthResponse.UserSummary(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName()),
                new AuthResponse.OrganizationSummary(organization.getId(), organization.getName(), organization.getSlug()),
                new AuthResponse.WorkspaceSummary(workspace.getId(), workspace.getName(), workspace.getEnvironment().name()),
                membership.getRole(),
                permissions,
                memberships
        );
    }

    private MembershipDocument selectMembership(List<MembershipDocument> memberships, String organizationId) {
        if (organizationId == null || organizationId.isBlank()) {
            return memberships.getFirst();
        }
        return memberships.stream()
                .filter(item -> item.getTenantId().equals(organizationId))
                .findFirst()
                .orElseThrow(() -> ApiException.forbidden("You are not a member of that organization"));
    }

    private void seedRoles(String tenantId) {
        for (Role role : RolePermissionCatalog.tenantRoles()) {
            RoleDefinitionDocument definition = new RoleDefinitionDocument();
            definition.setTenantId(tenantId);
            definition.setRole(role);
            definition.setPermissions(RolePermissionCatalog.defaultsFor(role));
            roleDefinitionRepository.save(definition);
        }
    }

    private String uniqueSlug(String organizationName) {
        String base = Slugifier.slugify(organizationName);
        String candidate = base;
        int suffix = 2;
        while (organizationRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix;
            suffix++;
        }
        return candidate;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static boolean ipAllowed(OrganizationDocument organization, String clientKey) {
        if (organization.getAllowedIps() == null || organization.getAllowedIps().isEmpty()) {
            return true;
        }
        return organization.getAllowedIps().stream().anyMatch(ip -> ip.equals(clientKey));
    }

    private AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw ApiException.unauthorized("Authentication required");
        }
        if (TenantContext.tenantIdOrNull() == null) {
            throw ApiException.unauthorized("Authentication required");
        }
        return user;
    }
}
