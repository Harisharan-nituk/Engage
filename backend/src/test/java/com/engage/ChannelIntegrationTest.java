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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChannelIntegrationTest {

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

    @BeforeEach
    void cleanDatabase() {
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
    void channelSettingsAreStoredAndReadyWhenConfigurationIsComplete() throws Exception {
        String token = register("channels-admin@shop.test", "Channels Co");

        mockMvc.perform(get("/api/v1/channels")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(9))
                .andExpect(jsonPath("$.data[0].channel").value("EMAIL"))
                .andExpect(jsonPath("$.data[0].configured").value(false))
                .andExpect(jsonPath("$.data[0].deliveryReady").value(false));

        mockMvc.perform(put("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider":"SMTP",
                                  "senderIdentity":"noreply@shop.test",
                                  "endpoint":"smtp.shop.test",
                                  "credential":"smtp-secret",
                                  "enabled":true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configured").value(true))
                .andExpect(jsonPath("$.data.credentialPresent").value(true))
                .andExpect(jsonPath("$.data.deliveryAdapterAvailable").value(true))
                .andExpect(jsonPath("$.data.deliveryReady").value(true))
                .andExpect(jsonPath("$.data.credential").doesNotExist())
                .andExpect(jsonPath("$.message").value("Channel settings saved. This channel is ready to send through the configured provider."));

        mockMvc.perform(get("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.senderIdentity").value("noreply@shop.test"))
                .andExpect(jsonPath("$.data.credentialPresent").value(true))
                .andExpect(jsonPath("$.data.credential").doesNotExist());

        mockMvc.perform(get("/api/v1/channels/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configuredChannels").value(1))
                .andExpect(jsonPath("$.data.deliveryReadyChannels").value(1));

        mockMvc.perform(put("/api/v1/channels/SMS")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"TWILIO","enabled":true}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void campaignAttemptsDeliveryAfterChannelSettingsAreSaved() throws Exception {
        String token = register("channels-campaign@shop.test", "Channel Campaign Co");

        mockMvc.perform(put("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider":"SENDGRID",
                                  "senderIdentity":"hello@shop.test",
                                  "credential":"sg-secret",
                                  "enabled":true
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"pune@shop.test","city":"Pune"}
                                """))
                .andExpect(status().isOk());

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

        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Configured email",
                                  "channel":"EMAIL",
                                  "segmentId":"%s",
                                  "body":"Settings exist, delivery does not."
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channelConfigured").value(true))
                .andExpect(jsonPath("$.data.deliveryConfigured").value(true))
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("campaignId").asText();

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/approve")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryAttempted").value(true))
                .andExpect(jsonPath("$.data.channelConfigured").value(true))
                .andExpect(jsonPath("$.data.deliveryConfigured").value(true));

        mockMvc.perform(get("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + token)
                        .param("sourceType", "CAMPAIGN")
                        .param("sourceId", campaignId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].status").value("FAILED"));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsChannelSettings() throws Exception {
        String first = register("channel-a@shop.test", "Channel A");
        String second = register("channel-b@shop.test", "Channel B");

        mockMvc.perform(put("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider":"SMTP",
                                  "senderIdentity":"a@shop.test",
                                  "endpoint":"smtp.a.test",
                                  "credential":"secret-a",
                                  "enabled":true
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configured").value(false))
                .andExpect(jsonPath("$.data.credentialPresent").value(false));
    }

    @Test
    void viewerCannotSaveChannelSettings() throws Exception {
        String adminToken = register("channel-owner@shop.test", "Channel Viewer Co");
        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"channel-viewer@shop.test","role":"VIEWER"}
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

        mockMvc.perform(put("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider":"SMTP",
                                  "senderIdentity":"noreply@shop.test",
                                  "endpoint":"smtp.shop.test",
                                  "credential":"smtp-secret",
                                  "enabled":true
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
