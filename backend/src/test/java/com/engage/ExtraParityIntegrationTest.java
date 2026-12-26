package com.engage;

import com.engage.alert.repository.AlertRuleRepository;
import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.campaign.repository.CampaignTriggerRepository;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.delivery.repository.InAppMessageRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.export.repository.DataExportRepository;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.personalization.repository.PlacementRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import com.engage.subscription.repository.SubscriptionGroupRepository;
import com.engage.subscription.repository.SubscriptionMembershipRepository;
import com.engage.suppression.repository.SuppressionRepository;
import com.engage.tracking.repository.PreferenceTokenRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExtraParityIntegrationTest {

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
    @Autowired private CustomerEventRepository customerEventRepository;
    @Autowired private SegmentRepository segmentRepository;
    @Autowired private SegmentMembershipRepository segmentMembershipRepository;
    @Autowired private CampaignRepository campaignRepository;
    @Autowired private CampaignAudienceRepository campaignAudienceRepository;
    @Autowired private CampaignTriggerRepository campaignTriggerRepository;
    @Autowired private ChannelConfigRepository channelConfigRepository;
    @Autowired private DeliveryLogRepository deliveryLogRepository;
    @Autowired private InAppMessageRepository inAppMessageRepository;
    @Autowired private SuppressionRepository suppressionRepository;
    @Autowired private SubscriptionGroupRepository subscriptionGroupRepository;
    @Autowired private SubscriptionMembershipRepository subscriptionMembershipRepository;
    @Autowired private PlacementRepository placementRepository;
    @Autowired private AlertRuleRepository alertRuleRepository;
    @Autowired private DataExportRepository dataExportRepository;
    @Autowired private PreferenceTokenRepository preferenceTokenRepository;

    @BeforeEach
    void clean() {
        preferenceTokenRepository.deleteAll();
        dataExportRepository.deleteAll();
        alertRuleRepository.deleteAll();
        placementRepository.deleteAll();
        subscriptionMembershipRepository.deleteAll();
        subscriptionGroupRepository.deleteAll();
        suppressionRepository.deleteAll();
        inAppMessageRepository.deleteAll();
        deliveryLogRepository.deleteAll();
        channelConfigRepository.deleteAll();
        campaignTriggerRepository.deleteAll();
        campaignAudienceRepository.deleteAll();
        campaignRepository.deleteAll();
        segmentMembershipRepository.deleteAll();
        segmentRepository.deleteAll();
        customerEventRepository.deleteAll();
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
    void suppressionInformGeofencePrivacyAndExportsUseStoredRecords() throws Exception {
        String token = register("extra-admin@shop.test", "Extra Co");
        mockMvc.perform(put("/api/v1/channels/IN_APP")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"INTERNAL","senderIdentity":"Engage","enabled":true}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"SMTP","senderIdentity":"noreply@shop.test","endpoint":"127.0.0.1:9","credential":"x","enabled":true}
                                """))
                .andExpect(status().isOk());

        String customerId = createCustomer(token, "riya@shop.test", "Pune");
        mockMvc.perform(post("/api/v1/suppressions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"channel":"EMAIL","destination":"riya@shop.test","reason":"bounce"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/inform/send")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","channel":"EMAIL","subject":"Hi","body":"Hello"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SKIPPED"))
                .andExpect(jsonPath("$.data.error").value("Destination is suppressed"));

        mockMvc.perform(post("/api/v1/inform/send")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","channel":"IN_APP","subject":"Hi","body":"Inbox hello"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SENT"));

        String segmentId = createPuneSegment(token);
        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Store visit",
                                  "channel":"IN_APP",
                                  "segmentId":"%s",
                                  "subject":"Nearby",
                                  "body":"Welcome {{firstName}}",
                                  "kind":"GEOFENCE",
                                  "triggerEventName":"Location Updated",
                                  "geofenceLatitude":18.52,
                                  "geofenceLongitude":73.85,
                                  "geofenceRadiusMeters":5000
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("campaignId").asText();
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/approve").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish").header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Location Updated","customerId":"%s","properties":{"latitude":18.53,"longitude":73.86}}
                                """.formatted(customerId)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/inbox").header("Authorization", "Bearer " + token).param("customerId", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/stop").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ARCHIVED"));

        mockMvc.perform(get("/api/v1/privacy/customers/" + customerId + "/export").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profile.customerId").value(customerId));
        mockMvc.perform(post("/api/v1/privacy/customers/" + customerId + "/erase").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/customers/" + customerId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/exports")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EVENTS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordCount").value(1));

        mockMvc.perform(post("/api/v1/alerts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Low sends\",\"metric\":\"sent\",\"threshold\":10}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/alerts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].firing").value(true));

        mockMvc.perform(put("/api/v1/channels/RCS")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"TWILIO","senderIdentity":"+15550001111","endpoint":"ACxxxxxxxx","credential":"token","enabled":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryReady").value(true));
    }

    private String createCustomer(String token, String email, String city) throws Exception {
        MvcResult customer = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","city":"%s","firstName":"Riya"}
                                """.formatted(email, city)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(customer.getResponse().getContentAsString()).path("data").path("customer").path("customerId").asText();
    }

    private String createPuneSegment(String token) throws Exception {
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
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString()).path("data").path("segmentId").asText();
        mockMvc.perform(post("/api/v1/segments/" + segmentId + "/evaluate").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        return segmentId;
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
