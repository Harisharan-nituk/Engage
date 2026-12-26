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
class AnalyticsIntegrationTest {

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
    void analyticsCountOnlyStoredRecords() throws Exception {
        String token = register("analytics-admin@shop.test", "Analytics Co");

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Product Viewed","email":"buyer@shop.test","occurredAt":"2026-12-01T10:00:00Z"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","email":"buyer@shop.test","occurredAt":"2026-12-02T10:00:00Z"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/analytics/customers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeProfiles").value(1))
                .andExpect(jsonPath("$.data.storedEvents").value(2))
                .andExpect(jsonPath("$.data.customersWithEvents").value(1))
                .andExpect(jsonPath("$.data.eventCounts.length()").value(2));

        mockMvc.perform(get("/api/v1/analytics/funnels")
                        .header("Authorization", "Bearer " + token)
                        .param("steps", "Product Viewed,Order Placed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.steps[0].customers").value(1))
                .andExpect(jsonPath("$.data.steps[1].customers").value(1));

        mockMvc.perform(get("/api/v1/analytics/funnels")
                        .header("Authorization", "Bearer " + token)
                        .param("steps", "Order Placed,Product Viewed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.steps[0].customers").value(1))
                .andExpect(jsonPath("$.data.steps[1].customers").value(0));

        mockMvc.perform(get("/api/v1/analytics/cohorts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cohorts[0].customers").value(1))
                .andExpect(jsonPath("$.data.cohorts[0].customersWithEvents").value(1))
                .andExpect(jsonPath("$.data.cohorts[0].storedEvents").value(2));

        mockMvc.perform(get("/api/v1/analytics/retention")
                        .header("Authorization", "Bearer " + token)
                        .param("days", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eligibleCustomers").value(1))
                .andExpect(jsonPath("$.data.retainedCustomers").value(1));

        mockMvc.perform(get("/api/v1/analytics/paths")
                        .header("Authorization", "Bearer " + token)
                        .param("event", "Product Viewed")
                        .param("direction", "FORWARD")
                        .param("steps", "3")
                        .param("windowHours", "48"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startingCustomers").value(1))
                .andExpect(jsonPath("$.data.nodes[0].eventName").value("Product Viewed"))
                .andExpect(jsonPath("$.data.links[0].customers").value(1));

        mockMvc.perform(get("/api/v1/analytics/paths")
                        .header("Authorization", "Bearer " + token)
                        .param("event", "Order Placed")
                        .param("direction", "REVERSE")
                        .param("steps", "3")
                        .param("windowHours", "48"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startingCustomers").value(1))
                .andExpect(jsonPath("$.data.direction").value("REVERSE"));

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
        mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Analytics campaign",
                                  "channel":"EMAIL",
                                  "segmentId":"%s",
                                  "body":"Stored only"
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/analytics/campaigns")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.campaigns").value(1))
                .andExpect(jsonPath("$.data.publishedCampaigns").value(0))
                .andExpect(jsonPath("$.data.campaignsWithDeliveryAttempted").value(0))
                .andExpect(jsonPath("$.data.items[0].deliveryAttempted").value(false));
    }

    @Test
    void tenantCannotSeeAnotherOrganizationsAnalytics() throws Exception {
        String first = register("analytics-a@shop.test", "Analytics A");
        String second = register("analytics-b@shop.test", "Analytics B");
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","email":"a@shop.test"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/analytics/customers")
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storedEvents").value(0))
                .andExpect(jsonPath("$.data.activeProfiles").value(0));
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
