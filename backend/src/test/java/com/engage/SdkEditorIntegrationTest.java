package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SdkEditorIntegrationTest {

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
    @Autowired private JourneyRepository journeyRepository;

    @BeforeEach
    void clean() {
        journeyRepository.deleteAll();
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
    void nativeSdkIdentifyTrackPushAndVisualEditorsPersistDrafts() throws Exception {
        String token = register("sdk-admin@shop.test", "Sdk Co");
        MvcResult apiKeyResult = mockMvc.perform(post("/api/v1/api-keys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mobile SDK\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String apiKey = objectMapper.readTree(apiKeyResult.getResponse().getContentAsString()).path("data").path("secret").asText();

        MvcResult identified = mockMvc.perform(post("/api/v1/sdk/identify")
                        .header("X-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"mobile@shop.test\",\"firstName\":\"Isha\",\"anonymousId\":\"ios-anon-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customer.customerId").isNotEmpty())
                .andReturn();
        String customerId = objectMapper.readTree(identified.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();

        mockMvc.perform(post("/api/v1/sdk/events")
                        .header("X-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"App Opened","customerId":"%s","platform":"IOS","source":"MOBILE_SDK"}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/sdk/push")
                        .header("X-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","pushToken":"ios-device-token","platform":"IOS"}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/sdk/events")
                        .header("X-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Push Received","customerId":"%s","platform":"IOS","properties":{"title":"Order packed"}}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        assertEquals("ios-device-token", customerProfileRepository.findByTenantIdAndCustomerId(
                customerProfileRepository.findAll().getFirst().getTenantId(), customerId).orElseThrow().getPushToken());

        mockMvc.perform(get("/api/v1/events").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.eventName=='Push Received')]").exists());

        MvcResult customer = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"riya@shop.test\",\"city\":\"Pune\",\"firstName\":\"Riya\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String segmentCustomer = objectMapper.readTree(customer.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventName\":\"Signed In\",\"customerId\":\"" + segmentCustomer + "\"}"))
                .andExpect(status().isOk());

        MvcResult segment = mockMvc.perform(post("/api/v1/segments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Pune customers","match":"ALL","rules":[{"type":"PROFILE","field":"city","operator":"EQUALS","value":"Pune"}]}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String segmentId = objectMapper.readTree(segment.getResponse().getContentAsString()).path("data").path("segmentId").asText();

        MvcResult campaign = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Visual welcome",
                                  "channel":"EMAIL",
                                  "segmentId":"%s",
                                  "subject":"Hello",
                                  "body":"# Welcome\\n\\nHello {{firstName}}",
                                  "contentBlocks":[{"type":"heading","text":"Welcome"},{"type":"paragraph","text":"Hello {{firstName}}"}]
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contentBlocks[0].type").value("heading"))
                .andReturn();
        String campaignId = objectMapper.readTree(campaign.getResponse().getContentAsString()).path("data").path("campaignId").asText();

        mockMvc.perform(patch("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Visual welcome",
                                  "channel":"EMAIL",
                                  "segmentId":"%s",
                                  "subject":"Hello again",
                                  "body":"# Welcome\\n\\nShop now",
                                  "contentBlocks":[{"type":"heading","text":"Welcome"},{"type":"button","text":"Shop now","href":"https://example.test"}]
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subject").value("Hello again"))
                .andExpect(jsonPath("$.data.contentBlocks[1].type").value("button"));

        MvcResult journey = mockMvc.perform(post("/api/v1/journeys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Visual journey","segmentId":"%s","steps":[{"type":"WAIT","waitHours":12}]}
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String journeyId = objectMapper.readTree(journey.getResponse().getContentAsString()).path("data").path("journeyId").asText();

        mockMvc.perform(patch("/api/v1/journeys/" + journeyId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Visual journey","segmentId":"%s","steps":[{"type":"WAIT","waitHours":6},{"type":"EVENT","eventName":"Order Placed"}]}
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.steps.length()").value(2))
                .andExpect(jsonPath("$.data.steps[0].waitHours").value(6));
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
