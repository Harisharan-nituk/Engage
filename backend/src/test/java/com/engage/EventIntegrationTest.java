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
class EventIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private OrganizationRepository organizationRepository;
    @Autowired
    private WorkspaceRepository workspaceRepository;
    @Autowired
    private MembershipRepository membershipRepository;
    @Autowired
    private RoleDefinitionRepository roleDefinitionRepository;
    @Autowired
    private InvitationRepository invitationRepository;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    @Autowired
    private AuditLogRepository auditLogRepository;
    @Autowired
    private CustomerProfileRepository customerProfileRepository;
    @Autowired
    private CustomerIdentityRepository customerIdentityRepository;
    @Autowired
    private IdentityConflictRepository identityConflictRepository;
    @Autowired
    private ProfileMergeRepository profileMergeRepository;
    @Autowired
    private CustomAttributeDefinitionRepository customAttributeDefinitionRepository;
    @Autowired
    private CustomerEventRepository customerEventRepository;

    @BeforeEach
    void cleanDatabase() {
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
    void ingestCreatesCustomerAndAppearsOnCustomer360() throws Exception {
        String token = register("events-admin@shop.test", "Events Co");

        MvcResult ingested = mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId":"evt-order-1",
                                  "eventName":"Order Placed",
                                  "email":"buyer@shop.test",
                                  "properties":{"amount":499},
                                  "source":"web"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicate").value(false))
                .andExpect(jsonPath("$.data.createdCustomer").value(true))
                .andExpect(jsonPath("$.data.event.eventName").value("Order Placed"))
                .andReturn();

        String customerId = objectMapper.readTree(ingested.getResponse().getContentAsString())
                .path("data").path("event").path("customerId").asText();

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "eventId":"evt-order-1",
                                  "eventName":"Order Placed",
                                  "email":"buyer@shop.test"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duplicate").value(true));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventCount").value(1))
                .andExpect(jsonPath("$.data.recentEvents[0].eventName").value("Order Placed"));

        mockMvc.perform(get("/api/v1/events/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storedEvents").value(1));
    }

    @Test
    void conflictingEventIdentitiesDoNotAttachToEitherProfile() throws Exception {
        String token = register("events-conflict@shop.test", "Event Conflict Co");

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"one@shop.test"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"9123456789"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"App Opened","email":"one@shop.test","phone":"9123456789"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.conflict").value(true))
                .andExpect(jsonPath("$.data.event.customerId").doesNotExist());

        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(1));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsEvents() throws Exception {
        String first = register("events-a@shop.test", "Events A");
        String second = register("events-b@shop.test", "Events B");

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventId":"private-event","eventName":"Login","email":"a@shop.test"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/events/private-event")
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", "Bearer " + second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(0));
    }

    @Test
    void viewerCannotIngestEvents() throws Exception {
        String adminToken = register("events-owner@shop.test", "Events Viewer Co");

        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"events-viewer@shop.test","role":"VIEWER"}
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

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Login","email":"blocked@shop.test"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/events")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk());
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
