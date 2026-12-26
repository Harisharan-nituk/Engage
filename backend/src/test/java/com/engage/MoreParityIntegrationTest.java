package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.audience.repository.AudienceDestinationRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.auth.service.Totp;
import com.engage.calculated.repository.CalculatedAttributeRepository;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.catalog.repository.CatalogItemRepository;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.coupon.repository.CouponAssignmentRepository;
import com.engage.coupon.repository.CouponPoolRepository;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.delivery.repository.InAppMessageRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.personalization.repository.PlacementRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import com.engage.suppression.repository.SuppressionRepository;
import com.engage.survey.repository.SurveyRepository;
import com.engage.survey.repository.SurveyResponseRepository;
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
class MoreParityIntegrationTest {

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
    @Autowired private ChannelConfigRepository channelConfigRepository;
    @Autowired private DeliveryLogRepository deliveryLogRepository;
    @Autowired private InAppMessageRepository inAppMessageRepository;
    @Autowired private CatalogItemRepository catalogItemRepository;
    @Autowired private CouponPoolRepository couponPoolRepository;
    @Autowired private CouponAssignmentRepository couponAssignmentRepository;
    @Autowired private CalculatedAttributeRepository calculatedAttributeRepository;
    @Autowired private CustomAttributeDefinitionRepository customAttributeDefinitionRepository;
    @Autowired private AudienceDestinationRepository audienceDestinationRepository;
    @Autowired private SuppressionRepository suppressionRepository;
    @Autowired private PlacementRepository placementRepository;
    @Autowired private SurveyRepository surveyRepository;
    @Autowired private SurveyResponseRepository surveyResponseRepository;

    @BeforeEach
    void clean() {
        surveyResponseRepository.deleteAll();
        surveyRepository.deleteAll();
        placementRepository.deleteAll();
        suppressionRepository.deleteAll();
        audienceDestinationRepository.deleteAll();
        calculatedAttributeRepository.deleteAll();
        customAttributeDefinitionRepository.deleteAll();
        couponAssignmentRepository.deleteAll();
        couponPoolRepository.deleteAll();
        catalogItemRepository.deleteAll();
        inAppMessageRepository.deleteAll();
        deliveryLogRepository.deleteAll();
        channelConfigRepository.deleteAll();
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
    void couponsRecommendationsRevenueFeedbackAndCalculatedAttributesUseStoredRecords() throws Exception {
        String token = register("more-admin@shop.test", "More Co");
        mockMvc.perform(put("/api/v1/channels/IN_APP")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"INTERNAL","senderIdentity":"Engage","enabled":true}
                                """))
                .andExpect(status().isOk());

        String customerId = createCustomer(token, "riya@shop.test", "Pune");
        mockMvc.perform(post("/api/v1/catalog")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"TEA-1","name":"Assam tea","category":"tea","price":10,"available":true}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/catalog")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"TEA-2","name":"Green tea","category":"tea","price":12,"available":true}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","customerId":"%s","properties":{"sku":"TEA-1","amount":40}}
                                """.formatted(customerId)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","customerId":"%s","properties":{"sku":"TEA-2","amount":12}}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/catalog/similar").param("sku", "TEA-1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sku").value("TEA-2"));
        mockMvc.perform(get("/api/v1/catalog/frequently-bought-together").param("sku", "TEA-1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sku").value("TEA-2"));
        mockMvc.perform(get("/api/v1/analytics/revenue").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orders").value(2))
                .andExpect(jsonPath("$.data.revenue").value(52.0));

        mockMvc.perform(post("/api/v1/calculated-attributes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"key":"order_count","label":"Order count","eventName":"Order Placed","aggregation":"COUNT"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/calculated-attributes/order_count/recompute").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profilesUpdated").value(1));

        MvcResult pool = mockMvc.perform(post("/api/v1/coupons")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Welcome","codes":["SAVE10"]}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String poolId = objectMapper.readTree(pool.getResponse().getContentAsString()).path("data").path("poolId").asText();

        String segmentId = createPuneSegment(token);
        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Coupon inbox",
                                  "channel":"IN_APP",
                                  "segmentId":"%s",
                                  "subject":"Offer",
                                  "body":"Use {{coupon}}",
                                  "couponPoolId":"%s",
                                  "displayType":"POPUP"
                                }
                                """.formatted(segmentId, poolId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("campaignId").asText();
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/clone").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.name").value("Coupon inbox copy"));
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/test-send")
                        .header("Authorization", "Bearer " + token)
                        .param("customerId", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SENT"));
        mockMvc.perform(get("/api/v1/inbox").param("customerId", customerId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].body").value("Use SAVE10"))
                .andExpect(jsonPath("$.data[0].displayType").value("POPUP"));

        mockMvc.perform(post("/api/v1/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"channel":"EMAIL","destination":"riya@shop.test","type":"BOUNCE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reason").value("bounce"));

        mockMvc.perform(post("/api/v1/inbound")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","channel":"SMS","body":"STOP"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.event.eventName").value("Inbound Message"));

        MvcResult destination = mockMvc.perform(post("/api/v1/audience-destinations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ads export","provider":"CUSTOM"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String destinationId = objectMapper.readTree(destination.getResponse().getContentAsString()).path("data").path("destinationId").asText();
        mockMvc.perform(post("/api/v1/audience-destinations/" + destinationId + "/sync")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"segmentId":"%s"}
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lastStatus").value("EXPORTED_LOCALLY"))
                .andExpect(jsonPath("$.data.acceptedByProvider").value(false))
                .andExpect(jsonPath("$.data.recordCount").value(1));

        MvcResult survey = mockMvc.perform(post("/api/v1/surveys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"NPS","question":"Recommend us?"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String surveyId = objectMapper.readTree(survey.getResponse().getContentAsString()).path("data").path("surveyId").asText();
        mockMvc.perform(post("/api/v1/surveys/" + surveyId + "/responses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","score":10}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nps").value(100));

        MvcResult setup = mockMvc.perform(post("/api/v1/auth/2fa/setup").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String secret = objectMapper.readTree(setup.getResponse().getContentAsString()).path("data").path("secret").asText();
        mockMvc.perform(post("/api/v1/auth/2fa/enable")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s"}
                                """.formatted(Totp.currentCode(secret))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(true));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"more-admin@shop.test","password":"Password123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authenticator code required"));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"more-admin@shop.test","password":"Password123","totpCode":"%s"}
                                """.formatted(Totp.currentCode(secret))))
                .andExpect(status().isOk());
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
