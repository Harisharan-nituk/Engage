package com.engage;

import com.engage.audit.repository.AuditLogRepository;
import com.engage.auth.repository.PasswordResetTokenRepository;
import com.engage.auth.repository.RefreshTokenRepository;
import com.engage.auth.repository.UserRepository;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.campaign.repository.CampaignTriggerRepository;
import com.engage.catalog.repository.CatalogItemRepository;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.consent.repository.ConsentRepository;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.repository.IdentityConflictRepository;
import com.engage.customer.repository.ProfileMergeRepository;
import com.engage.delivery.repository.CardMessageRepository;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.delivery.repository.InAppMessageRepository;
import com.engage.delivery.repository.OnSiteMessageRepository;
import com.engage.delivery.repository.QueuedDeliveryRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.organization.repository.InvitationRepository;
import com.engage.organization.repository.MembershipRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.organization.repository.WorkspaceRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import com.engage.survey.repository.SurveyRepository;
import com.engage.survey.repository.SurveyResponseRepository;
import com.engage.tracking.repository.MessageEngagementRepository;
import com.engage.tracking.repository.TrackingLinkRepository;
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
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ParityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private MembershipRepository membershipRepository;
    @Autowired private RoleDefinitionRepository roleDefinitionRepository;
    @Autowired private InvitationRepository invitationRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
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
    @Autowired private CampaignTriggerRepository campaignTriggerRepository;
    @Autowired private ChannelConfigRepository channelConfigRepository;
    @Autowired private DeliveryLogRepository deliveryLogRepository;
    @Autowired private InAppMessageRepository inAppMessageRepository;
    @Autowired private CatalogItemRepository catalogItemRepository;
    @Autowired private ConsentRepository consentRepository;
    @Autowired private TrackingLinkRepository trackingLinkRepository;
    @Autowired private MessageEngagementRepository messageEngagementRepository;
    @Autowired private CardMessageRepository cardMessageRepository;
    @Autowired private OnSiteMessageRepository onSiteMessageRepository;
    @Autowired private QueuedDeliveryRepository queuedDeliveryRepository;
    @Autowired private SurveyRepository surveyRepository;
    @Autowired private SurveyResponseRepository surveyResponseRepository;

    private SmtpSink smtpSink;

    @BeforeEach
    void cleanDatabase() {
        surveyResponseRepository.deleteAll();
        surveyRepository.deleteAll();
        queuedDeliveryRepository.deleteAll();
        onSiteMessageRepository.deleteAll();
        cardMessageRepository.deleteAll();
        messageEngagementRepository.deleteAll();
        trackingLinkRepository.deleteAll();
        consentRepository.deleteAll();
        catalogItemRepository.deleteAll();
        inAppMessageRepository.deleteAll();
        deliveryLogRepository.deleteAll();
        channelConfigRepository.deleteAll();
        campaignTriggerRepository.deleteAll();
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
        passwordResetTokenRepository.deleteAll();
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
    void passwordResetSendsOnlyWhenEmailChannelIsReady() throws Exception {
        smtpSink = SmtpSink.start();
        String token = register("reset-admin@shop.test", "Reset Co");
        configureSmtp(token, smtpSink.port());

        mockMvc.perform(post("/api/v1/auth/password-reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"reset-admin@shop.test"}
                                """))
                .andExpect(status().isOk());

        String resetToken = extractToken(smtpSink.messages(), "reset-password\\?token=([a-f0-9]+)");
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","password":"NewPassword123"}
                                """.formatted(resetToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"reset-admin@shop.test","password":"NewPassword123"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void openAndClickTrackingComeFromStoredDeliveries() throws Exception {
        smtpSink = SmtpSink.start();
        String token = register("track-admin@shop.test", "Track Co");
        configureSmtp(token, smtpSink.port());
        createCustomer(token, "riya@shop.test", "Pune", "Riya");
        String segmentId = createPuneSegment(token);
        String campaignId = createApprovePublish(
                token,
                segmentId,
                "EMAIL",
                "Hello {{firstName}}",
                "Visit https://example.test/offer",
                """
                        "conversionEventName":"Order Placed"
                        """
        );

        String message = smtpSink.messages().getFirst();
        String openToken = extractToken(List.of(message), "track/open/([a-f0-9]+)");
        String clickToken = extractToken(List.of(message), "track/click/([a-f0-9]+)");
        mockMvc.perform(get("/api/v1/track/open/" + openToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/track/click/" + clickToken)).andExpect(status().isFound());

        mockMvc.perform(get("/api/v1/analytics/campaigns")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sent").value(1))
                .andExpect(jsonPath("$.data.opens").value(1))
                .andExpect(jsonPath("$.data.clicks").value(1));

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","email":"riya@shop.test","properties":{"amount":1999}}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/analytics/campaigns")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.conversions").value(1))
                .andExpect(jsonPath("$.data.items[0].campaignId").value(campaignId));
    }

    @Test
    void rankedRecommendationsUseStoredCatalogInteractions() throws Exception {
        String token = register("recs-admin@shop.test", "Recs Co");
        String first = createCustomer(token, "a@shop.test", "Pune", "Asha");
        String second = createCustomer(token, "b@shop.test", "Pune", "Bina");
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
        ingestSku(token, first, "SHOE-1");
        ingestSku(token, first, "SHOE-2");
        ingestSku(token, second, "SHOE-1");

        mockMvc.perform(get("/api/v1/catalog/recommendations/ranked")
                        .header("Authorization", "Bearer " + token)
                        .param("customerId", second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sku").value("SHOE-2"))
                .andExpect(jsonPath("$.data[0].score").value(1.0));
    }

    @Test
    void triggeredCampaignCardsSurveysAndInsightsUseStoredRecords() throws Exception {
        String token = register("parity-admin@shop.test", "Parity Co");
        mockMvc.perform(put("/api/v1/channels/CARDS")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"INTERNAL","senderIdentity":"Engage","enabled":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryReady").value(true));

        String customerId = createCustomer(token, "riya@shop.test", "Pune", "Riya");
        String segmentId = createPuneSegment(token);
        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Cart reminder",
                                  "channel":"CARDS",
                                  "segmentId":"%s",
                                  "subject":"Still interested?",
                                  "body":"Come back for {{firstName}}",
                                  "kind":"TRIGGERED",
                                  "triggerEventName":"Added To Cart"
                                }
                                """.formatted(segmentId)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("campaignId").asText();
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/approve").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryAttempted").value(false));

        mockMvc.perform(get("/api/v1/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Added To Cart","customerId":"%s"}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/cards").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].body").value("Come back for Riya"));

        mockMvc.perform(post("/api/v1/surveys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"NPS","question":"How likely are you to recommend us?"}
                                """))
                .andExpect(status().isOk());
        String surveyId = objectMapper.readTree(mockMvc.perform(get("/api/v1/surveys").header("Authorization", "Bearer " + token))
                        .andReturn().getResponse().getContentAsString())
                .path("data").get(0).path("surveyId").asText();
        mockMvc.perform(post("/api/v1/surveys/" + surveyId + "/responses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":"%s","score":9}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.responses").value(1))
                .andExpect(jsonPath("$.data.averageScore").value(9.0));

        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Order Placed","customerId":"%s","properties":{"amount":50},"source":"web","platform":"ios","sessionId":"s1"}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/analytics/rfm").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customersWithPurchases").value(1));
        mockMvc.perform(get("/api/v1/analytics/reachability").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.withEmail").value(1));
        mockMvc.perform(get("/api/v1/analytics/sources").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sessions").value(1));
        mockMvc.perform(get("/api/v1/analytics/predictions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void quietHoursSkipCampaignSends() throws Exception {
        String token = register("quiet-admin@shop.test", "Quiet Co");
        mockMvc.perform(put("/api/v1/channels/IN_APP")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provider":"INTERNAL","senderIdentity":"Engage","enabled":true}
                                """))
                .andExpect(status().isOk());
        int hour = Instant.now().atZone(ZoneOffset.UTC).getHour();
        mockMvc.perform(patch("/api/v1/organizations/current")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Quiet Co","quietHoursEnabled":true,"quietHoursStartHour":%d,"quietHoursEndHour":%d}
                                """.formatted(hour, (hour + 1) % 24)))
                .andExpect(status().isOk());
        createCustomer(token, "riya@shop.test", "Pune", "Riya");
        String segmentId = createPuneSegment(token);
        String campaignId = createApprovePublish(token, segmentId, "IN_APP", "Hello", "Quiet body", null);
        mockMvc.perform(get("/api/v1/deliveries")
                        .header("Authorization", "Bearer " + token)
                        .param("sourceType", "CAMPAIGN")
                        .param("sourceId", campaignId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("SKIPPED"))
                .andExpect(jsonPath("$.data[0].error").value("Quiet hours"));
        mockMvc.perform(get("/api/v1/inbox").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    private void configureSmtp(String token, int port) throws Exception {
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
                                """.formatted(port)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryReady").value(true));
    }

    private String createApprovePublish(String token, String segmentId, String channel, String subject, String body, String extra) throws Exception {
        String extraJson = extra == null || extra.isBlank() ? "" : "," + extra;
        MvcResult created = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Parity campaign",
                                  "channel":"%s",
                                  "segmentId":"%s",
                                  "subject":"%s",
                                  "body":"%s"
                                  %s
                                }
                                """.formatted(channel, segmentId, subject, body, extraJson)))
                .andExpect(status().isOk())
                .andReturn();
        String campaignId = objectMapper.readTree(created.getResponse().getContentAsString()).path("data").path("campaignId").asText();
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/submit").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/approve").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/publish").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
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

    private void ingestSku(String token, String customerId, String sku) throws Exception {
        mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventName":"Product Viewed","customerId":"%s","properties":{"sku":"%s"}}
                                """.formatted(customerId, sku)))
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

    private String extractToken(List<String> messages, String regex) {
        Pattern pattern = Pattern.compile(regex);
        for (String message : messages) {
            Matcher matcher = pattern.matcher(message.replace("=\n", "").replace("=\r\n", ""));
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        throw new AssertionError("Token not found in SMTP messages: " + messages);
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
