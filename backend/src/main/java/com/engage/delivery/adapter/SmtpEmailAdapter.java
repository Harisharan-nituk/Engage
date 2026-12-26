package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.dto.DeliveryResult;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Component;

import java.util.Properties;

@Component
public class SmtpEmailAdapter implements ChannelAdapter {

    @Override
    public ChannelType channel() {
        return ChannelType.EMAIL;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.SMTP;
    }

    @Override
    public DeliveryResult send(
            ChannelConfigDocument config,
            String credential,
            CustomerProfileDocument profile,
            String destination,
            String subject,
            String body,
            String sourceId
    ) {
        if (destination == null || destination.isBlank()) {
            return DeliveryResult.failed(destination, "Customer has no email address");
        }
        try {
            HostPort hostPort = parse(config.getEndpoint());
            boolean local = isLocal(hostPort.host());
            Properties properties = new Properties();
            properties.put("mail.smtp.host", hostPort.host());
            properties.put("mail.smtp.port", String.valueOf(hostPort.port()));
            properties.put("mail.smtp.auth", "true");
            properties.put("mail.smtp.connectiontimeout", "10000");
            properties.put("mail.smtp.timeout", "15000");
            properties.put("mail.smtp.starttls.enable", local ? "false" : "true");
            Session session = Session.getInstance(properties, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(config.getSenderIdentity(), credential);
                }
            });
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(config.getSenderIdentity()));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(destination));
            message.setSubject(subject == null ? "" : subject, "UTF-8");
            if (body != null && body.startsWith("<!DOCTYPE html>")) {
                message.setContent(body, "text/html; charset=UTF-8");
            } else {
                message.setText(body == null ? "" : body, "UTF-8");
            }
            Transport.send(message);
            String[] ids = message.getHeader("Message-ID");
            return DeliveryResult.sent(destination, ids == null || ids.length == 0 ? "smtp-accepted" : ids[0]);
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }

    private HostPort parse(String endpoint) {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("SMTP host is missing");
        }
        String value = endpoint.trim();
        int colon = value.lastIndexOf(':');
        if (colon > 0 && colon < value.length() - 1 && value.substring(colon + 1).chars().allMatch(Character::isDigit)) {
            return new HostPort(value.substring(0, colon), Integer.parseInt(value.substring(colon + 1)));
        }
        return new HostPort(value, isLocal(value) ? 2525 : 587);
    }

    private boolean isLocal(String host) {
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
    }

    private record HostPort(String host, int port) {
    }
}
