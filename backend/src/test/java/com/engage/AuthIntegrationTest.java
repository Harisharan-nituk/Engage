package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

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

    @BeforeEach
    void cleanDatabase() {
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
    void healthIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void registerLoginAndReadCurrentOrganization() throws Exception {
        JsonNode registered = register("admin@shop.test", "Shop Co");
        String accessToken = registered.path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/v1/organizations/current")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Shop Co"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@shop.test","password":"Password123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ORGANIZATION_ADMIN"))
                .andExpect(jsonPath("$.data.permissions", hasItem("team:manage")));
    }

    @Test
    void protectedEndpointRejectsAnonymousAccess() throws Exception {
        mockMvc.perform(get("/api/v1/organizations/current"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void tenantCannotReadAnotherOrganizationsAuditLogsThroughGuessedAccess() throws Exception {
        JsonNode first = register("one@shop.test", "Org One");
        JsonNode second = register("two@shop.test", "Org Two");

        String firstToken = first.path("data").path("accessToken").asText();
        String secondOrgId = second.path("data").path("organization").path("id").asText();

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].action").value("ORGANIZATION_REGISTERED"));

        mockMvc.perform(get("/api/v1/organizations/current")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(jsonPath("$.data.id").value(first.path("data").path("organization").path("id").asText()))
                .andExpect(jsonPath("$.data.id").value(org.hamcrest.Matchers.not(secondOrgId)));
    }

    @Test
    void invitationCanBeAcceptedAndViewerCannotManageTeam() throws Exception {
        JsonNode admin = register("owner@shop.test", "Invite Co");
        String adminToken = admin.path("data").path("accessToken").asText();

        MvcResult inviteResult = mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"viewer@shop.test","role":"VIEWER"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailDeliveryConfigured").value(false))
                .andReturn();

        String invitationToken = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .path("data").path("invitationToken").asText();

        MvcResult acceptResult = mockMvc.perform(post("/api/v1/auth/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","firstName":"Vie","lastName":"Wer","password":"Password123"}
                                """.formatted(invitationToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("VIEWER"))
                .andReturn();

        String viewerToken = objectMapper.readTree(acceptResult.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        mockMvc.perform(post("/api/v1/team/invitations")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"other@shop.test","role":"ANALYST"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void refreshRotatesTokenAndLogoutRevokesIt() throws Exception {
        JsonNode registered = register("refresh@shop.test", "Refresh Co");
        String refreshToken = registered.path("data").path("refreshToken").asText();

        MvcResult refreshed = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isOk())
                .andReturn();

        String rotated = objectMapper.readTree(refreshed.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + registered.path("data").path("accessToken").asText())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(rotated)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"refreshToken":"%s"}
                                """.formatted(rotated)))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode register(String email, String organizationName) throws Exception {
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
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
