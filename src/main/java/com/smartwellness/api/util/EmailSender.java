package com.smartwellness.api.util;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public final class EmailSender {
    private EmailSender() {}

    public static boolean send(String recipient, String subject, String body) {
        String host = System.getenv("SMTP_HOST");
        String from = System.getenv("SMTP_FROM");
        String username = System.getenv("SMTP_USERNAME");
        String password = System.getenv("SMTP_PASSWORD");
        if (missing(host) || missing(from) || missing(username) || missing(password) || missing(recipient)) {
            return false;
        }
        String port = System.getenv().getOrDefault("SMTP_PORT", "587");
        Properties props = new Properties();
        props.setProperty("mail.smtp.host", host);
        props.setProperty("mail.smtp.port", port);
        props.setProperty("mail.smtp.auth", "true");
        props.setProperty("mail.smtp.starttls.enable", "true");
        props.setProperty("mail.smtp.starttls.required", "true");
        props.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        props.setProperty("mail.smtp.connectiontimeout", "10000");
        props.setProperty("mail.smtp.timeout", "10000");
        props.setProperty("mail.smtp.writetimeout", "10000");

        try {
            MimeMessage message = new MimeMessage(Session.getInstance(props));
            message.setFrom(new InternetAddress(from, true));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient, true));
            message.setSubject(subject, "UTF-8");
            message.setText(body, "UTF-8");
            Transport.send(message, username, password);
            return true;
        } catch (MessagingException e) {
            System.err.println("Smart ID reminder delivery failed: " + e.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean missing(String value) {
        return value == null || value.isBlank();
    }
}
