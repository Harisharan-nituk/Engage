package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.repository.IdentityConflictRepository;
import com.engage.customer.repository.ProfileMergeRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.journey.repository.JourneyRepository;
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
class JourneyIntegrationTest {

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
    @Autowired private ChannelConfigRepository channelConfigRepository;
    @Autowired private JourneyRepository journeyRepository;

    @BeforeEach
    void cleanDatabase() {
        journeyRepository.deleteAll();
        channelConfigRepository.deleteAll();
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
    void journeyDefinitionReferencesStoredSegmentAndCampaignWithoutExecution() throws Exception {
        String token = register("journeys-admin@shop.test", "Journeys Co");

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
                .andReturn();
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        MvcResult campaign = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Pune welcome",
                                  "channel":"EMAIL",
                                  "segmentId":"%s",
                                  "body":"Welcome"
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(campaign.getResponse().getContentAsString())
                .path("data").path("campaignId").asText();

        MvcResult created = mockMvc.perform(post("/api/v1/journeys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Pune onboarding",
                                  "segmentId":"%s",
                                  "steps":[
                                    {"type":"CAMPAIGN","campaignId":"%s"},
                                    {"type":"WAIT","waitHours":24},
                                    {"type":"EVENT","eventName":"Order Placed"}
                                  ]
                                }
                                """.formatted(segmentId, campaignId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.steps.length()").value(3))
                .andExpect(jsonPath("$.data.steps[0].campaignName").value("Pune welcome"))
                .andExpect(jsonPath("$.data.executionAttempted").value(false))
                .andExpect(jsonPath("$.data.executionReady").value(true))
                .andReturn();
        String journeyId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("journeyId").asText();

        mockMvc.perform(post("/api/v1/journeys/" + journeyId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.executionAttempted").value(false))
                .andExpect(jsonPath("$.data.executionReady").value(true))
                .andExpect(jsonPath("$.message").value("Journey published. Execute the journey to enroll customers currently in the entry segment."));

        mockMvc.perform(get("/api/v1/journeys/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.journeys").value(1))
                .andExpect(jsonPath("$.data.publishedJourneys").value(1));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.journeyHistory[0]").value("Pune onboarding · published, execution not attempted"));
    }

    @Test
    void journeyRejectsUnknownCampaign() throws Exception {
        String token = register("journeys-missing@shop.test", "Journey Missing Co");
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

        mockMvc.perform(post("/api/v1/journeys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Broken journey",
                                  "segmentId":"%s",
                                  "steps":[{"type":"CAMPAIGN","campaignId":"cmp_missing"}]
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tenantCannotReadAnotherOrganizationsJourney() throws Exception {
        String first = register("journey-a@shop.test", "Journey A");
        String second = register("journey-b@shop.test", "Journey B");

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

        MvcResult created = mockMvc.perform(post("/api/v1/journeys")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Private journey",
                                  "segmentId":"%s",
                                  "steps":[{"type":"WAIT","waitHours":2}]
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String journeyId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("journeyId").asText();

        mockMvc.perform(get("/api/v1/journeys/" + journeyId)
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isNotFound());
    }

    @Test
    void viewerCannotCreateJourneys() throws Exception {
        String adminToken = register("journey-owner@shop.test", "Journey Viewer Co");
        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"journey-viewer@shop.test","role":"VIEWER"}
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

        mockMvc.perform(post("/api/v1/journeys")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Blocked",
                                  "segmentId":"seg_missing",
                                  "steps":[{"type":"WAIT","waitHours":1}]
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
