package com.meerae.service;

import com.meerae.dao.EmailLogDAO;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Asynchronous Jakarta Mail notification service using Gmail SMTP.
 * Credentials are read strictly from environment variables (never hardcoded):
 *   MEERAE_SMTP_USER (or GMAIL_USER)
 *   MEERAE_SMTP_PASS (or GMAIL_APP_PASSWORD)
 * Optional overrides:
 *   MEERAE_SMTP_HOST (default: smtp.gmail.com)
 *   MEERAE_SMTP_PORT (default: 587)
 *   MEERAE_SMTP_FROM_NAME (default: MeeraE Developer)
 *   MEERAE_PORTAL_URL (default: http://localhost:8080/MeeraE/login.html)
 */
public class EmailService {

    private static final String DEFAULT_HOST = "smtp.gmail.com";
    private static final String DEFAULT_PORT = "587";
    private static final String DEFAULT_FROM_NAME = "MeeraE Developer";
    private static final String DEFAULT_PORTAL_URL = "http://localhost:8080/MeeraE/login.html";

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "meerae-email-worker");
        t.setDaemon(true);
        return t;
    });

    private final EmailLogDAO emailLogDAO = new EmailLogDAO();

    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }

    public void sendDocumentUploadedEmail(String recipientEmail, String clientName, String documentTitle, String category, String fileName) {
        if (isBlank(recipientEmail)) return;
        boolean isReceipt = category != null && category.toLowerCase().contains("receipt");
        String subject = isReceipt
                ? "Payment Receipt Uploaded – MeeraE Developer"
                : "New Document Uploaded – MeeraE Developer";
        String intro = isReceipt
                ? "A new payment receipt has been uploaded to your MeeraE Developer client portal."
                : "A new official document has been uploaded to your MeeraE Developer client portal.";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>" + intro + "</p>"
                + "<table style='border-collapse:collapse;width:100%;margin:16px 0;'>"
                + row("Document Title", documentTitle)
                + row("Category", isBlank(category) ? "Property Document" : category)
                + row("File Name", fileName)
                + "</table>"
                + "<p>Please log in to your Client Portal to view and download this file securely.</p>"
                + ctaButton("Log In &amp; Download Document");
        sendHtmlAsync(recipientEmail, subject, isReceipt ? "PAYMENT_RECEIPT_UPLOADED" : "DOCUMENT_UPLOADED", wrapTemplate(subject, body));
    }

    public void sendAgreementUploadedEmail(String recipientEmail, String clientName, String agreementTitle, String fileName, boolean isUpdate) {
        if (isBlank(recipientEmail)) return;
        String subject = isUpdate
                ? "Agreement Updated – MeeraE Developer"
                : "New Document Uploaded – MeeraE Developer";
        String intro = isUpdate
                ? "Your agreement on the MeeraE Developer client portal has been updated."
                : "A new agreement has been uploaded to your MeeraE Developer client portal.";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>" + intro + "</p>"
                + "<table style='border-collapse:collapse;width:100%;margin:16px 0;'>"
                + row("Agreement Title", agreementTitle)
                + row("File Name", fileName)
                + "</table>"
                + "<p>Please log in to your Client Portal under <strong>My Agreements</strong> to review and download the PDF.</p>"
                + ctaButton("View My Agreements");
        sendHtmlAsync(recipientEmail, subject, isUpdate ? "AGREEMENT_UPDATED" : "AGREEMENT_UPLOADED", wrapTemplate(subject, body));
    }

    public void sendPropertyUpdatedEmail(String recipientEmail, String clientName, String projectName, String status, String location) {
        if (isBlank(recipientEmail)) return;
        String subject = "Property Update: " + safeText(projectName) + " – MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>There is a new property and construction update for your assigned MeeraE Developer project.</p>"
                + "<table style='border-collapse:collapse;width:100%;margin:16px 0;'>"
                + row("Project", projectName)
                + row("Location", location)
                + row("Current Status", status)
                + "</table>"
                + "<p>Log in to your Client Portal to view the latest property details.</p>"
                + ctaButton("Open Client Portal");
        sendHtmlAsync(recipientEmail, subject, "PROPERTY_UPDATED", wrapTemplate("Property Update", body));
    }

    public void sendProjectAssignmentEmail(String recipientEmail, String clientName, String projectName, String unitNumber) {
        if (isBlank(recipientEmail)) return;
        String subject = "Residence Assignment Updated – MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>Your residence assignment has been updated by the MeeraE Developer management team.</p>"
                + "<table style='border-collapse:collapse;width:100%;margin:16px 0;'>"
                + row("Assigned Project", isBlank(projectName) ? "Pending Assignment" : projectName)
                + row("Unit Number", isBlank(unitNumber) ? "TBD" : unitNumber)
                + "</table>"
                + "<p>Log in to your Client Portal to review your profile and property details.</p>"
                + ctaButton("View My Profile");
        sendHtmlAsync(recipientEmail, subject, "PROJECT_ASSIGNED", wrapTemplate("Residence Assignment", body));
    }

    public void sendComplaintResponseEmail(String recipientEmail, String clientName, String complaintTitle, String status, String ownerResponse) {
        if (isBlank(recipientEmail)) return;
        String subject = "Complaint Status Update – MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>The MeeraE Developer team has updated your support request.</p>"
                + "<table style='border-collapse:collapse;width:100%;margin:16px 0;'>"
                + row("Complaint", complaintTitle)
                + row("New Status", status)
                + row("Owner Response", isBlank(ownerResponse) ? "No additional remarks provided." : ownerResponse)
                + "</table>"
                + "<p>You can track full details and attachments in your Client Portal.</p>"
                + ctaButton("View Complaints &amp; Support");
        sendHtmlAsync(recipientEmail, subject, "COMPLAINT_UPDATED", wrapTemplate("Complaint Status Update", body));
    }

    public void sendAccountStatusEmail(String recipientEmail, String clientName, boolean blocked) {
        if (isBlank(recipientEmail)) return;
        String subject = "Account Status Update – MeeraE Developer";
        String statusText = blocked ? "Temporarily Deactivated / Blocked" : "Active";
        String detail = blocked
                ? "Your MeeraE Developer client portal access has been temporarily restricted by the administrator. Please contact our support team for assistance."
                : "Your MeeraE Developer client portal account is now active. You may log in to access your documents and property updates.";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>" + detail + "</p>"
                + "<table style='border-collapse:collapse;width:100%;margin:16px 0;'>"
                + row("Account Status", statusText)
                + "</table>"
                + (blocked ? "" : ctaButton("Log In to Portal"));
        sendHtmlAsync(recipientEmail, subject, blocked ? "ACCOUNT_BLOCKED" : "ACCOUNT_ACTIVATED", wrapTemplate("Account Status Update", body));
    }

    public void sendWelcomeEmail(String recipientEmail, String clientName) {
        if (isBlank(recipientEmail)) return;
        String subject = "Welcome to MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<p>Welcome to <strong>MeeraE Developer</strong>! Your client portal account has been created successfully.</p>"
                + "<p>From your personal dashboard, you can view your assigned residence, download official agreements and payment receipts, track updates, and submit support requests.</p>"
                + ctaButton("Access Your Client Portal");
        sendHtmlAsync(recipientEmail, subject, "CLIENT_WELCOME", wrapTemplate("Welcome to MeeraE Developer", body));
    }

    public void sendEnquiryConfirmationEmail(String recipientEmail, String fullName, String interestedProject) {
        if (isBlank(recipientEmail)) return;
        String subject = "Enquiry Received – MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(fullName)) + ",</p>"
                + "<p>Thank you for your interest in <strong>" + escapeHtml(safeText(interestedProject)) + "</strong>.</p>"
                + "<p>Our private client advisory team has received your enquiry and will connect with you shortly to assist with floor plans, pricing, or scheduling a site visit.</p>";
        sendHtmlAsync(recipientEmail, subject, "ENQUIRY_RECEIVED", wrapTemplate("Thank You for Your Enquiry", body));
    }

    public void sendAnnouncementEmail(String recipientEmail, String clientName, String announcementSubject, String messageBody) {
        if (isBlank(recipientEmail)) return;
        String subject = isBlank(announcementSubject)
                ? "Important Announcement – MeeraE Developer"
                : announcementSubject + " – MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(clientName)) + ",</p>"
                + "<div style='background:#faf7f7;border-left:4px solid #9c2929;padding:12px 16px;margin:16px 0;white-space:pre-line;'>"
                + escapeHtml(safeText(messageBody))
                + "</div>"
                + ctaButton("Visit Client Portal");
        sendHtmlAsync(recipientEmail, subject, "ANNOUNCEMENT", wrapTemplate("Owner Announcement", body));
    }

    public void sendPasswordResetEmail(String recipientEmail, String userName, String resetUrl) {
        if (isBlank(recipientEmail) || isBlank(resetUrl)) return;
        String subject = "Reset Your Password – MeeraE Developer";
        String body = ""
                + "<p>Dear " + escapeHtml(safeName(userName)) + ",</p>"
                + "<p>We received a request to reset the password for your <strong>MeeraE Developer</strong> portal account.</p>"
                + "<p>Click the button below to choose a new password. This link will expire in <strong>30 minutes</strong>.</p>"
                + "<p style='margin:20px 0 8px;'>"
                + "<a href='" + escapeHtml(resetUrl) + "' style='display:inline-block;background:#9c2929;color:#ffffff;text-decoration:none;padding:10px 20px;border-radius:5px;font-weight:bold;font-size:14px;'>"
                + "Reset My Password</a></p>"
                + "<p style='font-size:12px;color:#666;word-break:break-all;'>If the button does not work, copy and paste this link into your browser:<br/>"
                + escapeHtml(resetUrl) + "</p>"
                + "<p style='font-size:12px;color:#666;'>If you did not request a password reset, you can safely ignore this email.</p>";
        sendHtmlAsync(recipientEmail, subject, "PASSWORD_RESET", wrapTemplate("Password Reset Request", body));
    }

    private void sendHtmlAsync(String recipientEmail, String subject, String eventType, String htmlContent) {
        EXECUTOR.submit(() -> sendHtmlSync(recipientEmail, subject, eventType, htmlContent));
    }

    private void sendHtmlSync(String recipientEmail, String subject, String eventType, String htmlContent) {
        String brevoKey = firstNonBlank(System.getenv("MEERAE_BREVO_API_KEY"), System.getenv("BREVO_API_KEY"));
        String fromName = firstNonBlank(System.getenv("MEERAE_SMTP_FROM_NAME"), DEFAULT_FROM_NAME);
        String smtpUser = firstNonBlank(System.getenv("MEERAE_SMTP_USER"), System.getenv("GMAIL_USER"));
        String fromEmail = firstNonBlank(System.getenv("MEERAE_FROM_EMAIL"), smtpUser);

        if (!isBlank(brevoKey)) {
            if (isBlank(fromEmail)) {
                String msg = "Sender email not configured (set MEERAE_FROM_EMAIL or MEERAE_SMTP_USER).";
                System.err.println("[EmailService] SKIPPED email to " + recipientEmail + ": " + msg);
                emailLogDAO.log(recipientEmail, subject, eventType, "SKIPPED", msg);
                return;
            }
            sendViaBrevoHttps(brevoKey, fromEmail, fromName, recipientEmail, subject, eventType, htmlContent);
            return;
        }

        String smtpPass = firstNonBlank(System.getenv("MEERAE_SMTP_PASS"), System.getenv("GMAIL_APP_PASSWORD"));
        String smtpHost = firstNonBlank(System.getenv("MEERAE_SMTP_HOST"), DEFAULT_HOST);
        String smtpPort = firstNonBlank(System.getenv("MEERAE_SMTP_PORT"), DEFAULT_PORT);

        if (isBlank(smtpUser) || isBlank(smtpPass)) {
            String msg = "Email credentials not configured (set MEERAE_BREVO_API_KEY + MEERAE_FROM_EMAIL, or MEERAE_SMTP_USER + MEERAE_SMTP_PASS).";
            System.err.println("[EmailService] SKIPPED email to " + recipientEmail + ": " + msg);
            emailLogDAO.log(recipientEmail, subject, eventType, "SKIPPED", msg);
            return;
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", smtpPort);
        props.put("mail.smtp.ssl.trust", smtpHost);
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");

        Session mailSession = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUser, smtpPass);
            }
        });

        try {
            MimeMessage message = new MimeMessage(mailSession);
            message.setFrom(new InternetAddress(smtpUser, fromName, "UTF-8"));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
            message.setSubject(subject, "UTF-8");
            message.setContent(htmlContent, "text/html; charset=UTF-8");
            Transport.send(message);
            emailLogDAO.log(recipientEmail, subject, eventType, "SENT", null);
        } catch (MessagingException | UnsupportedEncodingException e) {
            System.err.println("[EmailService] FAILED sending email to " + recipientEmail + ": " + e.getMessage());
            emailLogDAO.log(recipientEmail, subject, eventType, "FAILED", e.getMessage());
        }
    }

    private void sendViaBrevoHttps(String apiKey, String fromEmail, String fromName,
                                   String recipientEmail, String subject, String eventType, String htmlContent) {
        String payload = "{"
                + "\"sender\":{\"name\":" + jsonString(fromName) + ",\"email\":" + jsonString(fromEmail) + "},"
                + "\"to\":[{\"email\":" + jsonString(recipientEmail) + "}],"
                + "\"subject\":" + jsonString(subject) + ","
                + "\"htmlContent\":" + jsonString(htmlContent)
                + "}";
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(15))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                emailLogDAO.log(recipientEmail, subject, eventType, "SENT", null);
            } else {
                String err = "Brevo HTTP " + resp.statusCode() + ": " + resp.body();
                System.err.println("[EmailService] FAILED sending email to " + recipientEmail + ": " + err);
                emailLogDAO.log(recipientEmail, subject, eventType, "FAILED", err);
            }
        } catch (Exception e) {
            System.err.println("[EmailService] FAILED sending email via Brevo to " + recipientEmail + ": " + e.getMessage());
            emailLogDAO.log(recipientEmail, subject, eventType, "FAILED", e.getMessage());
        }
    }

    private static String jsonString(String s) {
        if (s == null) return "\"\"";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private String wrapTemplate(String heading, String innerBody) {
        return "<!DOCTYPE html><html><body style='margin:0;padding:0;background:#f5f5f5;font-family:Arial,Helvetica,sans-serif;color:#222;'>"
                + "<div style='max-width:600px;margin:24px auto;background:#ffffff;border-radius:8px;overflow:hidden;border:1px solid #e5e5e5;'>"
                + "<div style='background:#9c2929;color:#ffffff;padding:20px 24px;'>"
                + "<h2 style='margin:0;font-size:20px;letter-spacing:0.4px;'>MeeraE Developer</h2>"
                + "<p style='margin:4px 0 0;font-size:13px;opacity:0.9;'>" + escapeHtml(heading) + "</p>"
                + "</div>"
                + "<div style='padding:24px;line-height:1.6;font-size:14px;'>"
                + innerBody
                + "<hr style='border:none;border-top:1px solid #eee;margin:24px 0;'/>"
                + "<p style='font-size:12px;color:#777;margin:0;'>This is an automated notification from MeeraE Developer. Please do not reply directly to this email.</p>"
                + "</div></div></body></html>";
    }

    private String ctaButton(String label) {
        String portalUrl = firstNonBlank(System.getenv("MEERAE_PORTAL_URL"), DEFAULT_PORTAL_URL);
        return "<p style='margin:20px 0 8px;'>"
                + "<a href='" + escapeHtml(portalUrl) + "' style='display:inline-block;background:#9c2929;color:#ffffff;text-decoration:none;padding:10px 20px;border-radius:5px;font-weight:bold;font-size:14px;'>"
                + label + "</a></p>";
    }

    private String row(String label, String value) {
        return "<tr>"
                + "<td style='padding:8px 12px;border:1px solid #eee;background:#fafafa;font-weight:bold;width:36%;'>" + escapeHtml(label) + "</td>"
                + "<td style='padding:8px 12px;border:1px solid #eee;'>" + escapeHtml(safeText(value)) + "</td>"
                + "</tr>";
    }

    private static String safeName(String name) {
        return isBlank(name) ? "Valued Client" : name;
    }

    private static String safeText(String text) {
        return text == null ? "" : text;
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (!isBlank(primary)) return primary.trim();
        return fallback;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
