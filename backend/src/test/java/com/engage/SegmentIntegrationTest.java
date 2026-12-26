package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.repository.IdentityConflictRepository;
import com.engage.customer.repository.ProfileMergeRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegmentIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private MembershipRepository membershipRepository;
    @Autowired private RoleDefinitionRepository roleDefinitionRepository;
    @Autowired private InvitationRepository invitationRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private CustomerProfileRepository customerProfileRepository;
    @Autowired private CustomerIdentityRepository customerIdentityRepository;
    @Autowired private IdentityConflictRepository identityConflictRepository;
    @Autowired private ProfileMergeRepository profileMergeRepository;
    @Autowired private CustomAttributeDefinitionRepository customAttributeDefinitionRepository;
    @Autowired private CustomerEventRepository customerEventRepository;
    @Autowired private SegmentRepository segmentRepository;
    @Autowired private SegmentMembershipRepository segmentMembershipRepository;

    @BeforeEach
    void cleanDatabase() {
        segmentMembershipRepository.deleteAll();
        segmentRepository.deleteAll();
        customerEventRepository.deleteAll();
        customAttributeDefinitionRepository.deleteAll();
        profileMergeRepository.deleteAll();
        identityConflictRepository.deleteAll();
        customerIdentityRepository.deleteAll();
        customerProfileRepository.deleteAll();
        auditLogRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        invitationRepository.deleteAll();
        roleDefinitionRepository.deleteAll();
        membershipRepository.deleteAll();
        workspaceRepository.deleteAll();
        organizationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void segmentMembershipComesFromStoredProfilesAndEvents() throws Exception {
        String token = register("segments-admin@shop.test", "Segments Co");

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"pune@shop.test","firstName":"Pune","city":"Pune"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"delhi@shop.test","firstName":"Delhi","city":"Delhi"}
                                """))
                .andExpect(status().isOk());

        MvcResult created = mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Pune customers",
                                  "match":"ALL",
                                  "rules":[{"type":"PROFILE","field":"city","operator":"EQUALS","value":"Pune"}]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.memberCount").value(1))
                .andReturn();

        String segmentId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        mockMvc.perform(get("/api/v1/segments/" + segmentId + "/members")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andExpect(jsonPath("$.data.items[0].email").value("pune@shop.test"));

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","email":"pune@shop.test"}
                                """))
                .andExpect(status().isOk());

        MvcResult buyers = mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Buyers",
                                  "match":"ALL",
                                  "rules":[{"type":"EVENT","field":"Order Placed","operator":"PERFORMED"}]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.memberCount").value(1))
                .andReturn();

        String buyerSegmentId = objectMapper.readTree(buyers.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        mockMvc.perform(get("/api/v1/segments/" + buyerSegmentId + "/members")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.items[0].email").value("pune@shop.test"));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsSegment() throws Exception {
        String first = register("seg-a@shop.test", "Seg A");
        String second = register("seg-b@shop.test", "Seg B");

        MvcResult created = mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Has email",
                                  "match":"ALL",
                                  "rules":[{"type":"PROFILE","field":"email","operator":"EXISTS"}]
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String segmentId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        mockMvc.perform(get("/api/v1/segments/" + segmentId)
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isNotFound());
    }

    @Test
    void viewerCannotCreateSegments() throws Exception {
        String adminToken = register("seg-owner@shop.test", "Seg Viewer Co");
        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"seg-viewer@shop.test","role":"VIEWER"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String invitationToken = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .path("data").path("invitationToken").asText();
        MvcResult acceptResult = mockMvc.perform(post("/api/v1/auth/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","firstName":"Vie","lastName":"Wer","password":"Password123"}
                                """.formatted(invitationToken)))
                .andExpect(status().isOk())
                .andReturn();
        String viewerToken = objectMapper.readTree(acceptResult.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Blocked",
                                  "match":"ALL",
                                  "rules":[{"type":"PROFILE","field":"email","operator":"EXISTS"}]
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    private String register(String email, String organizationName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName":"Ada",
                                  "lastName":"Lovelace",
                                  "email":"%s",
                                  "password":"Password123",
                                  "organizationName":"%s"
                                }
                                """.formatted(email, organizationName)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.path("data").path("accessToken").asText();
    }
}
