package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampaignIntegrationTest {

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
    @Autowired private CampaignRepository campaignRepository;

    @BeforeEach
    void cleanDatabase() {
        campaignRepository.deleteAll();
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
    void campaignUsesSegmentAudienceAndDoesNotClaimDelivery() throws Exception {
        String token = register("campaigns-admin@shop.test", "Campaigns Co");

        MvcResult customer = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"pune@shop.test","firstName":"Pune","city":"Pune"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String customerId = objectMapper.readTree(customer.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();

        MvcResult segment = mockMvc.perform(post("/api/v1/segments")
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
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Pune welcome",
                                  "channel":"EMAIL",
                                  "segmentId":"%s",
                                  "subject":"Hello Pune",
                                  "body":"Welcome to the Pune audience."
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.audienceCount").value(1))
                .andExpect(jsonPath("$.data.deliveryAttempted").value(false))
                .andExpect(jsonPath("$.data.channelConfigured").value(false))
                .andExpect(jsonPath("$.data.deliveryConfigured").value(false))
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("campaignId").asText();

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_APPROVAL"));

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/approve")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.audienceCount").value(1))
                .andExpect(jsonPath("$.data.deliveryAttempted").value(false))
                .andExpect(jsonPath("$.message").value("Campaign published. The channel is not ready to send, so no messages were sent."));

        mockMvc.perform(get("/api/v1/campaigns/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.campaigns").value(1))
                .andExpect(jsonPath("$.data.publishedCampaigns").value(1));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.campaignHistory[0]").value("Pune welcome · EMAIL · published, delivery not attempted"));
    }

    @Test
    void publishWithoutApprovalWhenOrganizationAllowsIt() throws Exception {
        String token = register("campaigns-open@shop.test", "Open Campaigns");
        mockMvc.perform(patch("/api/v1/organizations/current")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Open Campaigns","campaignApprovalRequired":false}
                                """))
                .andExpect(status().isOk());

        MvcResult segment = mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + token)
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
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Open send",
                                  "channel":"SMS",
                                  "segmentId":"%s",
                                  "body":"No provider is connected."
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("campaignId").asText();

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.deliveryAttempted").value(false));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsCampaign() throws Exception {
        String first = register("camp-a@shop.test", "Camp A");
        String second = register("camp-b@shop.test", "Camp B");

        MvcResult segment = mockMvc.perform(post("/api/v1/segments")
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
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Private campaign",
                                  "channel":"PUSH",
                                  "segmentId":"%s",
                                  "body":"Tenant isolated."
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("campaignId").asText();

        mockMvc.perform(get("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isNotFound());
    }

    @Test
    void viewerCannotCreateCampaigns() throws Exception {
        String adminToken = register("camp-owner@shop.test", "Camp Viewer Co");
        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"camp-viewer@shop.test","role":"VIEWER"}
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

        mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Blocked",
                                  "channel":"EMAIL",
                                  "segmentId":"seg_missing",
                                  "body":"Should not be created."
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
