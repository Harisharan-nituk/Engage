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
class CustomerIntegrationTest {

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
    void createAndResolveCustomerByEmail() throws Exception {
        String token = register("cdp-admin@shop.test", "CDP Co");

        MvcResult created = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"Buyer@Shop.test","firstName":"Riya","phone":"+91 98765 43210"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(true))
                .andExpect(jsonPath("$.data.customer.email").value("buyer@shop.test"))
                .andReturn();

        String customerId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"buyer@shop.test","lastName":"Shah","city":"Pune"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(false))
                .andExpect(jsonPath("$.data.customer.customerId").value(customerId))
                .andExpect(jsonPath("$.data.customer.lastName").value("Shah"));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identities.length()").value(2))
                .andExpect(jsonPath("$.data.eventCount").value(0))
                .andExpect(jsonPath("$.data.segmentMemberships.length()").value(0));
    }

    @Test
    void conflictingIdentitiesAreNotMergedAutomatically() throws Exception {
        String token = register("conflict-admin@shop.test", "Conflict Co");

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"one@shop.test","firstName":"One"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"9876543210","firstName":"Two"}
                                """))
                .andExpect(status().isOk());

        MvcResult conflict = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"one@shop.test","phone":"9876543210"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.conflict").value(true))
                .andReturn();

        String conflictId = objectMapper.readTree(conflict.getResponse().getContentAsString())
                .path("data").path("conflictId").asText();

        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(2));

        mockMvc.perform(get("/api/v1/identity-conflicts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(conflictId));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsCustomer() throws Exception {
        String firstToken = register("tenant-a@shop.test", "Tenant A");
        String secondToken = register("tenant-b@shop.test", "Tenant B");

        MvcResult created = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + firstToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"private@shop.test","firstName":"Private"}
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String customerId = objectMapper.readTree(created.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(0));
    }

    @Test
    void viewerCannotCreateCustomers() throws Exception {
        String adminToken = register("viewer-owner@shop.test", "Viewer Co");

        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"viewer-cdp@shop.test","role":"VIEWER"}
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

        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"blocked@shop.test"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk());
    }

    @Test
    void mergeMovesIdentitiesOntoTheSurvivingProfile() throws Exception {
        String token = register("merge-admin@shop.test", "Merge Co");

        String survivingId = createCustomer(token, """
                {"email":"keep@shop.test","firstName":"Keep"}
                """);
        String sourceId = createCustomer(token, """
                {"phone":"9123456789","firstName":"Source"}
                """);

        mockMvc.perform(post("/api/v1/customers/" + survivingId + "/merge")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceCustomerId":"%s"}
                                """.formatted(sourceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerId").value(survivingId))
                .andExpect(jsonPath("$.data.phone").value("9123456789"));

        mockMvc.perform(get("/api/v1/customers/" + survivingId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identities.length()").value(2));

        mockMvc.perform(get("/api/v1/customers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.totalItems").value(1));
    }

    private String createCustomer(String token, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();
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
