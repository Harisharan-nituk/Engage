package com.engage;

import com.engage.apikey.repository.ApiKeyRepository;
import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.catalog.repository.CatalogItemRepository;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.consent.repository.ConsentRepository;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.repository.IdentityConflictRepository;
import com.engage.customer.repository.ProfileMergeRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.journey.repository.JourneyEnrollmentRepository;
import com.engage.journey.repository.JourneyRepository;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import com.engage.template.repository.MessageTemplateRepository;
import com.engage.transactional.repository.TransactionalMessageRepository;
import com.engage.transactional.repository.TransactionalTriggerRepository;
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
class EngagementModulesIntegrationTest {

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
    @Autowired private CampaignAudienceRepository campaignAudienceRepository;
    @Autowired private ChannelConfigRepository channelConfigRepository;
    @Autowired private JourneyRepository journeyRepository;
    @Autowired private JourneyEnrollmentRepository journeyEnrollmentRepository;
    @Autowired private MessageTemplateRepository messageTemplateRepository;
    @Autowired private ConsentRepository consentRepository;
    @Autowired private CatalogItemRepository catalogItemRepository;
    @Autowired private ApiKeyRepository apiKeyRepository;
    @Autowired private TransactionalMessageRepository transactionalMessageRepository;
    @Autowired private TransactionalTriggerRepository transactionalTriggerRepository;

    @BeforeEach
    void cleanDatabase() {
        transactionalTriggerRepository.deleteAll();
        transactionalMessageRepository.deleteAll();
        apiKeyRepository.deleteAll();
        catalogItemRepository.deleteAll();
        consentRepository.deleteAll();
        messageTemplateRepository.deleteAll();
        journeyEnrollmentRepository.deleteAll();
        journeyRepository.deleteAll();
        channelConfigRepository.deleteAll();
        campaignAudienceRepository.deleteAll();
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
    void remainingModulesUseStoredRecordsWithoutFakeDelivery() throws Exception {
        String token = register("modules-admin@shop.test", "Modules Co");

        MvcResult customer = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"riya@shop.test","firstName":"Riya","lastName":"Shah","city":"Pune"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String customerId = objectMapper.readTree(customer.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();

        mockMvc.perform(post("/api/v1/templates")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Welcome","channel":"EMAIL","subject":"Hello {{firstName}}","body":"Hi {{firstName}} from {{city}}"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateId").isNotEmpty());

        mockMvc.perform(post("/api/v1/personalization/preview")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","subject":"Hello {{firstName}}","body":"Hi {{firstName}} from {{city}} {{missing}}"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subject").value("Hello Riya"))
                .andExpect(jsonPath("$.data.body").value("Hi Riya from Pune "))
                .andExpect(jsonPath("$.data.missingTokens[0]").value("missing"));

        mockMvc.perform(put("/api/v1/consents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","channel":"EMAIL","status":"OPTED_OUT"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPTED_OUT"));

        MvcResult segment = mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Pune customers","match":"ALL","rules":[{"type":"PROFILE","field":"city","operator":"EQUALS","value":"Pune"}]}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();

        MvcResult campaign = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Pune welcome","channel":"EMAIL","segmentId":"%s","body":"Welcome","holdoutPercent":0}
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(campaign.getResponse().getContentAsString())
                .path("data").path("campaignId").asText();

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.audienceCount").value(0));

        mockMvc.perform(post("/api/v1/catalog")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SHOE-1","name":"Trail shoe","category":"shoes","price":1999,"available":true}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/catalog")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SHOE-2","name":"Road shoe","category":"shoes","price":1499,"available":true}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Product Viewed","customerId":"%s","properties":{"sku":"SHOE-1"}}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/catalog/recommendations")
                        .header("Authorization", "Bearer " + token)
                        .param("customerId", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].sku").value("SHOE-2"));

        MvcResult transactional = mockMvc.perform(post("/api/v1/transactional")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Order receipt","eventName":"Order Placed","channel":"SMS","body":"Thanks {{firstName}}"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String messageId = objectMapper.readTree(transactional.getResponse().getContentAsString())
                .path("data").path("messageId").asText();
        mockMvc.perform(post("/api/v1/transactional/" + messageId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","customerId":"%s"}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/transactional/triggers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].deliveryAttempted").value(false))
                .andExpect(jsonPath("$.data[0].customerId").value(customerId));

        MvcResult journey = mockMvc.perform(post("/api/v1/journeys")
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
                .andReturn();
        String journeyId = objectMapper.readTree(journey.getResponse().getContentAsString())
                .path("data").path("journeyId").asText();
        mockMvc.perform(post("/api/v1/journeys/" + journeyId + "/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/journeys/" + journeyId + "/execute")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].customerId").value(customerId))
                .andExpect(jsonPath("$.data[0].status").value("WAITING"))
                .andExpect(jsonPath("$.data[0].currentStepIndex").value(1))
                .andExpect(jsonPath("$.data[0].deliveryAttempted").value(false));

        MvcResult apiKey = mockMvc.perform(post("/api/v1/api-keys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Storefront"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.secret").isNotEmpty())
                .andReturn();
        String secret = objectMapper.readTree(apiKey.getResponse().getContentAsString())
                .path("data").path("secret").asText();

        mockMvc.perform(get("/api/v1/api-keys")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].secret").doesNotExist());

        mockMvc.perform(post("/api/v1/events")
                        .header("X-Api-Key", secret)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"App Opened","email":"riya@shop.test"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.event.eventName").value("App Opened"));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsTemplate() throws Exception {
        String first = register("modules-a@shop.test", "Modules A");
        String second = register("modules-b@shop.test", "Modules B");
        MvcResult created = mockMvc.perform(post("/api/v1/templates")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Private","channel":"EMAIL","body":"Secret"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String templateId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("templateId").asText();
        mockMvc.perform(get("/api/v1/templates/" + templateId)
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isNotFound());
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
