package com.engage.organization.service;

import com.engage.audit.service.AuditService;
import com.engage.auth.document.UserDocument;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.common.util.Hashing;
import com.engage.config.SecurityProperties;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.service.DeliveryService;
import com.engage.organization.document.InvitationDocument;
import com.engage.organization.document.MembershipDocument;
import com.engage.organization.dto.InvitationResponse;
import com.engage.organization.dto.InviteMemberRequest;
import com.engage.organization.dto.MemberResponse;
import com.engage.organization.dto.UpdateMemberRoleRequest;
import com.engage.organization.enums.InvitationStatus;
import com.engage.organization.enums.MembershipStatus;
import com.engage.organization.enums.Role;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TeamService {

    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final InvitationRepository invitationRepository;
    private final SecurityProperties securityProperties;
    private final DeliveryService deliveryService;
    private final AuditService auditService;

    public TeamService(
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            InvitationRepository invitationRepository,
            SecurityProperties securityProperties,
            DeliveryService deliveryService,
            AuditService auditService
    ) {
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.securityProperties = securityProperties;
        this.deliveryService = deliveryService;
        this.auditService = auditService;
    }

    public List<MemberResponse> listMembers() {
        String tenantId = TenantContext.requireTenantId();
        return membershipRepository.findByTenantIdOrderByCreatedAtAsc(tenantId).stream()
                .map(this::toMember)
                .toList();
    }

    public List<InvitationResponse> listPendingInvitations() {
        return invitationRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(
                        TenantContext.requireTenantId(),
                        InvitationStatus.PENDING
                ).stream()
                .map(invitation -> toInvitation(invitation, null, false))
                .toList();
    }

    public InvitationResponse invite(InviteMemberRequest request) {
        if (request.role() == Role.SUPER_ADMIN) {
            throw ApiException.badRequest("SUPER_ADMIN cannot be assigned inside an organization");
        }
        if (!RolePermissionCatalog.tenantRoles().contains(request.role())) {
            throw ApiException.badRequest("Role is not available for organization members");
        }

        String tenantId = TenantContext.requireTenantId();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        userRepository.findByEmail(email).ifPresent(user -> {
            if (membershipRepository.findByTenantIdAndUserId(tenantId, user.getId()).isPresent()) {
                throw ApiException.conflict("This user is already a member of the organization");
            }
        });
        invitationRepository.findByTenantIdAndEmailAndStatus(tenantId, email, InvitationStatus.PENDING)
                .ifPresent(existing -> {
                    throw ApiException.conflict("A pending invitation already exists for this email");
                });

        String rawToken = Hashing.randomToken();
        InvitationDocument invitation = new InvitationDocument();
        invitation.setTenantId(tenantId);
        invitation.setEmail(email);
        invitation.setRole(request.role());
        invitation.setInvitedByUserId(TenantContext.requireUserId());
        invitation.setTokenHash(Hashing.sha256(rawToken));
        invitation.setExpiresAt(Instant.now().plusSeconds(securityProperties.invitationHours() * 3600));
        invitation.setStatus(InvitationStatus.PENDING);
        invitation = invitationRepository.save(invitation);

        DeliveryResult delivery = deliveryService.deliverToAddress(
                tenantId,
                CampaignChannel.EMAIL,
                email,
                "You are invited to Engage",
                "Use this invitation token to join the organization: " + rawToken,
                DeliverySourceType.INVITATION,
                invitation.getId()
        );
        auditService.recordCurrent("MEMBER_INVITED", "invitation", invitation.getId(), Map.of(
                "email", email,
                "role", request.role().name(),
                "emailSent", delivery.status() == DeliveryStatus.SENT
        ));
        return toInvitation(invitation, rawToken, delivery.status() == DeliveryStatus.SENT);
    }

    public MemberResponse updateRole(String membershipId, UpdateMemberRoleRequest request) {
        if (request.role() == Role.SUPER_ADMIN || !RolePermissionCatalog.tenantRoles().contains(request.role())) {
            throw ApiException.badRequest("Role is not available for organization members");
        }
        MembershipDocument membership = requireMembership(membershipId);
        if (membership.getRole() == Role.ORGANIZATION_ADMIN && request.role() != Role.ORGANIZATION_ADMIN) {
            ensureAnotherAdminRemains(membership);
        }
        membership.setRole(request.role());
        membership = membershipRepository.save(membership);
        auditService.recordCurrent("MEMBER_ROLE_UPDATED", "membership", membership.getId(), Map.of("role", request.role().name()));
        return toMember(membership);
    }

    public void disableMember(String membershipId) {
        MembershipDocument membership = requireMembership(membershipId);
        if (membership.getUserId().equals(TenantContext.requireUserId())) {
            throw ApiException.badRequest("You cannot disable your own membership");
        }
        if (membership.getRole() == Role.ORGANIZATION_ADMIN) {
            ensureAnotherAdminRemains(membership);
        }
        membership.setStatus(MembershipStatus.DISABLED);
        membershipRepository.save(membership);
        auditService.recordCurrent("MEMBER_DISABLED", "membership", membership.getId(), Map.of());
    }

    private void ensureAnotherAdminRemains(MembershipDocument membership) {
        long admins = membershipRepository.countByTenantIdAndRoleAndStatus(
                membership.getTenantId(),
                Role.ORGANIZATION_ADMIN,
                MembershipStatus.ACTIVE
        );
        if (admins <= 1) {
            throw ApiException.badRequest("The organization must keep at least one active administrator");
        }
    }

    private MembershipDocument requireMembership(String membershipId) {
        MembershipDocument membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> ApiException.notFound("Member not found"));
        if (!membership.getTenantId().equals(TenantContext.requireTenantId())) {
            throw ApiException.notFound("Member not found");
        }
        return membership;
    }

    private MemberResponse toMember(MembershipDocument membership) {
        UserDocument user = userRepository.findById(membership.getUserId()).orElse(null);
        return new MemberResponse(
                membership.getId(),
                membership.getUserId(),
                user == null ? null : user.getEmail(),
                user == null ? null : user.getFirstName(),
                user == null ? null : user.getLastName(),
                membership.getRole(),
                membership.getStatus(),
                membership.getCreatedAt()
        );
    }

    private InvitationResponse toInvitation(InvitationDocument invitation, String rawToken, boolean emailSent) {
        return new InvitationResponse(
                invitation.getId(),
                invitation.getEmail(),
                invitation.getRole(),
                invitation.getStatus(),
                invitation.getExpiresAt(),
                rawToken,
                emailSent
        );
    }
}
