package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.repository.IdentityConflictRepository;
import com.engage.customer.repository.ProfileMergeRepository;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.delivery.repository.InAppMessageRepository;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeliveryIntegrationTest {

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
    @Autowired private DeliveryLogRepository deliveryLogRepository;
    @Autowired private InAppMessageRepository inAppMessageRepository;

    private SmtpSink smtpSink;

    @BeforeEach
    void cleanDatabase() {
        inAppMessageRepository.deleteAll();
        deliveryLogRepository.deleteAll();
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

    @AfterEach
    void stopSink() {
        if (smtpSink != null) {
            smtpSink.close();
        }
    }

    @Test
    void inAppCampaignStoresInboxMessageAfterPublish() throws Exception {
        String token = register("delivery-inapp@shop.test", "Delivery InApp Co");
        mockMvc.perform(put("/api/v1/channels/IN_APP")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"INTERNAL","senderIdentity":"Engage","enabled":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryReady").value(true));

        String customerId = createCustomer(token, "riya@shop.test", "Pune", "Riya");
        String segmentId = createPuneSegment(token);
        String campaignId = createApprovePublish(token, segmentId, "IN_APP", "Hello {{firstName}}", "Welcome {{firstName}}");

        mockMvc.perform(get("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryAttempted").value(true));

        mockMvc.perform(get("/api/v1/inbox")
                        .header("Authorization", "Bearer " + token)
                        .param("customerId", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("Hello Riya"))
                .andExpect(jsonPath("$.data[0].body").value("Welcome Riya"));

        mockMvc.perform(get("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + token)
                        .param("sourceType", "CAMPAIGN")
                        .param("sourceId", campaignId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("SENT"));
    }

    @Test
    void smtpCampaignDeliversToLocalSink() throws Exception {
        smtpSink = SmtpSink.start();
        String token = register("delivery-smtp@shop.test", "Delivery Smtp Co");
        mockMvc.perform(put("/api/v1/channels/EMAIL")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider":"SMTP",
                                  "senderIdentity":"noreply@shop.test",
                                  "endpoint":"127.0.0.1:%d",
                                  "credential":"smtp-secret",
                                  "enabled":true
                                }
                                """.formatted(smtpSink.port())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryReady").value(true));

        createCustomer(token, "riya@shop.test", "Pune", "Riya");
        String segmentId = createPuneSegment(token);
        String campaignId = createApprovePublish(token, segmentId, "EMAIL", "Hello {{firstName}}", "Welcome {{firstName}} from Pune");

        mockMvc.perform(get("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + token)
                        .param("sourceType", "CAMPAIGN")
                        .param("sourceId", campaignId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("SENT"))
                .andExpect(jsonPath("$.data[0].destination").value("riya@shop.test"));

        assertTrue(smtpSink.messages().stream().anyMatch(message -> message.contains("Welcome Riya from Pune")));
    }

    private String createApprovePublish(String token, String segmentId, String channel, String subject, String body) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Delivery campaign",
                                  "channel":"%s",
                                  "segmentId":"%s",
                                  "subject":"%s",
                                  "body":"%s"
                                }
                                """.formatted(channel, segmentId, subject, body)))
                .andExpect(status().isOk())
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
                .andExpect(jsonPath("$.data.deliveryAttempted").value(true));
        return campaignId;
    }

    private String createCustomer(String token, String email, String city, String firstName) throws Exception {
        MvcResult customer = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","city":"%s","firstName":"%s"}
                                """.formatted(email, city, firstName)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(customer.getResponse().getContentAsString())
                .path("data").path("customer").path("customerId").asText();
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
        return objectMapper.readTree(segment.getResponse().getContentAsString())
                .path("data").path("segmentId").asText();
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

    private static final class SmtpSink implements AutoCloseable {
        private final ServerSocket serverSocket;
        private final Thread thread;
        private final List<String> messages = new CopyOnWriteArrayList<>();
        private volatile boolean running = true;

        private SmtpSink(ServerSocket serverSocket) {
            this.serverSocket = serverSocket;
            this.thread = new Thread(this::acceptLoop, "smtp-sink");
            this.thread.setDaemon(true);
            this.thread.start();
        }

        static SmtpSink start() throws Exception {
            return new SmtpSink(new ServerSocket(0));
        }

        int port() {
            return serverSocket.getLocalPort();
        }

        List<String> messages() {
            return new ArrayList<>(messages);
        }

        private void acceptLoop() {
            while (running) {
                try (Socket socket = serverSocket.accept()) {
                    handle(socket);
                } catch (Exception ignored) {
                    if (!running) {
                        return;
                    }
                }
            }
        }

        private void handle(Socket socket) throws Exception {
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            writer.print("220 engage-sink\r\n");
            writer.flush();
            String line;
            StringBuilder data = new StringBuilder();
            boolean inData = false;
            while ((line = reader.readLine()) != null) {
                if (inData) {
                    if (".".equals(line)) {
                        messages.add(data.toString());
                        writer.print("250 stored\r\n");
                        writer.flush();
                        inData = false;
                        data.setLength(0);
                    } else {
                        data.append(line).append('\n');
                    }
                    continue;
                }
                String upper = line.toUpperCase();
                if (upper.startsWith("EHLO") || upper.startsWith("HELO")) {
                    writer.print("250-engage-sink\r\n250 AUTH PLAIN LOGIN\r\n");
                } else if (upper.startsWith("AUTH LOGIN")) {
                    writer.print("334 VXNlcm5hbWU6\r\n");
                    writer.flush();
                    reader.readLine();
                    writer.print("334 UGFzc3dvcmQ6\r\n");
                    writer.flush();
                    reader.readLine();
                    writer.print("235 authenticated\r\n");
                } else if (upper.startsWith("AUTH PLAIN")) {
                    if (line.trim().equalsIgnoreCase("AUTH PLAIN")) {
                        writer.print("334\r\n");
                        writer.flush();
                        reader.readLine();
                    }
                    writer.print("235 authenticated\r\n");
                } else if (upper.startsWith("AUTH")) {
                    writer.print("235 authenticated\r\n");
                } else if (upper.startsWith("MAIL") || upper.startsWith("RCPT") || upper.startsWith("RSET")) {
                    writer.print("250 ok\r\n");
                } else if (upper.startsWith("DATA")) {
                    writer.print("354 end with .\r\n");
                    inData = true;
                } else if (upper.startsWith("QUIT")) {
                    writer.print("221 bye\r\n");
                    writer.flush();
                    return;
                } else {
                    writer.print("250 ok\r\n");
                }
                writer.flush();
            }
        }

        @Override
        public void close() {
            running = false;
            try {
                serverSocket.close();
            } catch (Exception ignored) {
            }
        }
    }
}
