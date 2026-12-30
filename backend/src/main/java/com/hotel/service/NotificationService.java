package com.hotel.service;

import com.hotel.config.ExternalApiProperties;
import com.hotel.dto.ExternalApiDtos.IntegrationStatusResponse;
import com.hotel.dto.ExternalApiDtos.NotificationResult;
import com.hotel.entity.Guest;
import com.hotel.entity.HousekeepingTask;
import com.hotel.entity.Reservation;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final RestClient restClient;
    private final ExternalApiProperties props;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public NotificationService(RestClient externalRestClient,
                               ExternalApiProperties props,
                               ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.restClient = externalRestClient;
        this.props = props;
        this.mailSenderProvider = mailSenderProvider;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logEmailConfigStatus() {
        boolean userSet = props.getMailUsername() != null && !props.getMailUsername().isBlank();
        boolean passSet = props.getMailPassword() != null && !props.getMailPassword().isBlank();
        boolean resendSet = props.isResendConfigured();
        log.info("Email integration status -> provider={}, emailConfigured={}, mailUsernameSet={}, mailPasswordSet={}, resendKeySet={}",
                props.getActiveEmailProvider(),
                props.isEmailConfigured(),
                userSet,
                passSet,
                resendSet);
    }

    public IntegrationStatusResponse getStatus() {
        return new IntegrationStatusResponse(
                props.getHotelCity(),
                props.getCountryCode(),
                props.getBaseCurrency(),
                true,
                true,
                true,
                true,
                props.isEmailConfigured(),
                props.getActiveEmailProvider(),
                props.isSmsConfigured(),
                "Twilio"
        );
    }

    public NotificationResult notifyGuestRegistered(Guest guest) {
        String recipient = guest != null ? guest.getEmail() : null;
        if (recipient == null || recipient.isBlank()) {
            return new NotificationResult("EMAIL", null, false, "SKIPPED", "Guest has no email address.");
        }

        String subject = "Welcome! Your Guest Profile is Ready (" + guest.getGuestCode() + ")";
        StringBuilder rows = new StringBuilder();
        rows.append(detailRow("Guest Code", "<span style=\"font-family: 'Courier New', monospace; background:#e2e8f0; color:#0f172a; padding:2px 8px; border-radius:4px; font-weight:700;\">"
                + escapeHtml(guest.getGuestCode()) + "</span>"));
        rows.append(detailRow("Full Name", escapeHtml(guest.getFullName())));
        rows.append(detailRow("Phone", escapeHtml(guest.getPhone())));
        rows.append(detailRow("Email", escapeHtml(recipient)));
        if (guest.getAddress() != null && !guest.getAddress().isBlank()) {
            rows.append(detailRow("Address", escapeHtml(guest.getAddress())));
        }

        String html = buildEmailLayout(
                "PROFILE CONFIRMED",
                "#dcfce7", "#166534",
                "Welcome to Hotel Operations",
                "Hello " + escapeHtml(guest.getFullName()) + ",",
                "Thank you for registering with our front desk. Your guest profile is now active and ready for reservations. Keep your guest code handy for quick check-ins.",
                "Guest Profile Summary",
                rows.toString(),
                null,
                "Once a room reservation is made under your profile, you will receive a full booking confirmation email with your room number, dates, and total amount."
        );

        return sendEmail(recipient, subject, html, "Guest=" + guest.getGuestCode());
    }

    public NotificationResult notifyReservationEvent(Reservation reservation, String eventLabel) {
        String recipient = reservation.getGuest() != null ? reservation.getGuest().getEmail() : null;
        if (recipient == null || recipient.isBlank()) {
            return new NotificationResult("EMAIL", null, false, "SKIPPED", "Guest has no email address.");
        }

        String guestName = reservation.getGuest().getFullName();
        String roomNumber = reservation.getRoom() != null ? reservation.getRoom().getRoomNumber() : "-";
        String roomType = (reservation.getRoom() != null && reservation.getRoom().getRoomType() != null)
                ? reservation.getRoom().getRoomType().getTypeName()
                : null;
        String roomDisplay = roomType != null
                ? "Room " + escapeHtml(roomNumber) + " &middot; " + escapeHtml(roomType)
                : "Room " + escapeHtml(roomNumber);

        long nights = 0;
        if (reservation.getCheckInDate() != null && reservation.getCheckOutDate() != null) {
            nights = Math.max(0, ChronoUnit.DAYS.between(reservation.getCheckInDate(), reservation.getCheckOutDate()));
        }
        String nightsLabel = nights > 0 ? nights + (nights == 1 ? " night" : " nights") : "-";

        String badgeBg;
        String badgeColor;
        String badgeText;
        String heading;
        String intro;
        String closing;
        String subject;

        switch (eventLabel) {
            case "CONFIRMED" -> {
                badgeBg = "#dbeafe"; badgeColor = "#1d4ed8"; badgeText = "BOOKING CONFIRMED";
                heading = "Your Reservation is Confirmed";
                intro = "We're delighted to host you. Here are the details for your upcoming stay.";
                closing = "Please share your reservation number at the front desk when you arrive. We look forward to welcoming you!";
                subject = "Booking Confirmed: " + reservation.getReservationNumber() + " (Room " + roomNumber + ")";
            }
            case "CHECKED_IN" -> {
                badgeBg = "#dcfce7"; badgeColor = "#166534"; badgeText = "CHECKED IN";
                heading = "Welcome — Enjoy Your Stay";
                intro = "You are now checked in to <strong>" + escapeHtml("Room " + roomNumber) + "</strong>. Everything is ready for you.";
                closing = "Need fresh towels, housekeeping, or local recommendations? Reach out to our front desk anytime.";
                subject = "Welcome! Checked In to Room " + roomNumber + " (" + reservation.getReservationNumber() + ")";
            }
            case "CHECKED_OUT" -> {
                badgeBg = "#f1f5f9"; badgeColor = "#334155"; badgeText = "CHECKED OUT";
                heading = "Thank You for Staying With Us";
                intro = "Your check-out is complete. Below is your stay summary for your records.";
                closing = "We hope you had a comfortable stay and look forward to welcoming you back soon. Safe travels!";
                subject = "Stay Summary & Check-Out: " + reservation.getReservationNumber();
            }
            case "CANCELLED" -> {
                badgeBg = "#fee2e2"; badgeColor = "#991b1b"; badgeText = "CANCELLED";
                heading = "Reservation Cancelled";
                intro = "Your reservation below has been cancelled as requested.";
                closing = "If this was a mistake or you would like to rebook for new dates, our front desk will be happy to assist you.";
                subject = "Reservation Cancelled: " + reservation.getReservationNumber();
            }
            default -> {
                badgeBg = "#f1f5f9"; badgeColor = "#334155"; badgeText = escapeHtml(eventLabel);
                heading = "Reservation Update";
                intro = "Your reservation status has been updated to <strong>" + escapeHtml(eventLabel) + "</strong>.";
                closing = "Contact our front desk if you have any questions about your stay.";
                subject = "Reservation " + eventLabel + ": " + reservation.getReservationNumber();
            }
        }

        StringBuilder rows = new StringBuilder();
        rows.append(detailRow("Reservation #", "<span style=\"font-family: 'Courier New', monospace; background:#e2e8f0; color:#0f172a; padding:2px 8px; border-radius:4px; font-weight:700;\">"
                + escapeHtml(reservation.getReservationNumber()) + "</span>"));
        rows.append(detailRow("Room", roomDisplay));
        rows.append(detailRow("Check-In", String.valueOf(reservation.getCheckInDate())));
        rows.append(detailRow("Check-Out", String.valueOf(reservation.getCheckOutDate())));
        rows.append(detailRow("Duration", nightsLabel));
        rows.append(detailRow("Guests", String.valueOf(reservation.getGuestCount())));

        String totalHighlight = reservation.getTotalAmount() != null
                ? detailTotalRow(
                        "Total Amount",
                        escapeHtml(props.getBaseCurrency()) + " " + String.format("%.2f", reservation.getTotalAmount())
                )
                : null;

        String html = buildEmailLayout(
                badgeText,
                badgeBg, badgeColor,
                heading,
                "Hello " + escapeHtml(guestName) + ",",
                intro,
                "Stay Summary",
                rows.toString(),
                totalHighlight,
                closing
        );

        return sendEmail(recipient, subject, html, "Event=" + eventLabel + " Reservation=" + reservation.getReservationNumber());
    }

    private String buildEmailLayout(String badgeText,
                                    String badgeBg,
                                    String badgeColor,
                                    String heading,
                                    String greeting,
                                    String introHtml,
                                    String cardTitle,
                                    String detailRowsHtml,
                                    String totalRowHtml,
                                    String closingText) {
        String city = escapeHtml(props.getHotelCity());
        String totalSection = totalRowHtml != null ? totalRowHtml : "";
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                </head>
                <body style="margin:0; padding:0; background-color:#f1f5f9; font-family:-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; color:#1e293b;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background-color:#f1f5f9; padding:32px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="max-width:560px; background-color:#ffffff; border:1px solid #e2e8f0; border-radius:14px; overflow:hidden; box-shadow:0 4px 16px rgba(15,23,42,0.06);">
                          <!-- Brand Header -->
                          <tr>
                            <td style="background-color:#0f172a; padding:24px 32px;">
                              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0">
                                <tr>
                                  <td style="color:#ffffff; font-size:18px; font-weight:700; letter-spacing:0.3px;">
                                    Hotel Operations
                                  </td>
                                  <td align="right" style="color:#94a3b8; font-size:12px; letter-spacing:0.5px; text-transform:uppercase;">
                                    %s
                                  </td>
                                </tr>
                              </table>
                            </td>
                          </tr>
                          <!-- Main Content -->
                          <tr>
                            <td style="padding:32px 32px 24px 32px;">
                              <span style="display:inline-block; background-color:%s; color:%s; font-size:11px; font-weight:700; letter-spacing:0.6px; padding:5px 12px; border-radius:999px; text-transform:uppercase;">
                                %s
                              </span>
                              <h1 style="margin:16px 0 12px 0; font-size:24px; line-height:1.25; color:#0f172a; font-weight:700;">
                                %s
                              </h1>
                              <p style="margin:0 0 8px 0; font-size:15px; line-height:1.6; color:#334155;">
                                %s
                              </p>
                              <p style="margin:0 0 24px 0; font-size:15px; line-height:1.6; color:#475569;">
                                %s
                              </p>
                              <!-- Summary Card -->
                              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background-color:#f8fafc; border:1px solid #e2e8f0; border-radius:10px; overflow:hidden;">
                                <tr>
                                  <td colspan="2" style="padding:12px 18px; background-color:#f1f5f9; border-bottom:1px solid #e2e8f0; font-size:11px; font-weight:700; color:#64748b; text-transform:uppercase; letter-spacing:0.7px;">
                                    %s
                                  </td>
                                </tr>
                                %s
                                %s
                              </table>
                              <p style="margin:24px 0 0 0; font-size:14px; line-height:1.6; color:#475569;">
                                %s
                              </p>
                            </td>
                          </tr>
                          <!-- Footer -->
                          <tr>
                            <td style="background-color:#f8fafc; border-top:1px solid #e2e8f0; padding:18px 32px; text-align:center;">
                              <p style="margin:0 0 4px 0; font-size:12px; font-weight:600; color:#475569;">
                                Hotel Operations Front Desk &middot; %s
                              </p>
                              <p style="margin:0; font-size:11px; color:#94a3b8;">
                                This is an automated notification regarding your guest profile or reservation.
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(
                city,
                badgeBg, badgeColor, badgeText,
                heading,
                greeting,
                introHtml,
                cardTitle,
                detailRowsHtml,
                totalSection,
                escapeHtml(closingText),
                city
        );
    }

    private static String detailRow(String label, String valueHtml) {
        return """
                <tr>
                  <td style="padding:10px 18px; border-bottom:1px solid #e2e8f0; font-size:13px; color:#64748b; width:40%%;">%s</td>
                  <td align="right" style="padding:10px 18px; border-bottom:1px solid #e2e8f0; font-size:13px; font-weight:600; color:#0f172a;">%s</td>
                </tr>
                """.formatted(escapeHtml(label), valueHtml);
    }

    private static String detailTotalRow(String label, String valueHtml) {
        return """
                <tr>
                  <td style="padding:14px 18px; background-color:#eef2ff; font-size:14px; font-weight:700; color:#0f172a;">%s</td>
                  <td align="right" style="padding:14px 18px; background-color:#eef2ff; font-size:16px; font-weight:700; color:#1d4ed8;">%s</td>
                </tr>
                """.formatted(escapeHtml(label), valueHtml);
    }

    private NotificationResult sendEmail(String recipient, String subject, String html, String context) {
        if (props.isSmtpConfigured()) {
            JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
            if (mailSender != null) {
                try {
                    MimeMessage message = mailSender.createMimeMessage();
                    MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
                    helper.setFrom(props.getMailUsername());
                    helper.setTo(recipient);
                    helper.setSubject(subject);
                    helper.setText(html, true);
                    mailSender.send(message);

                    log.info("[Email sent via Gmail SMTP] {} To={}", context, recipient);
                    return new NotificationResult("EMAIL", recipient, true, "SENT", "Email sent via Gmail SMTP.");
                } catch (Exception ex) {
                    log.warn("Failed to send SMTP email ({}): {}", context, ex.getMessage());
                    return new NotificationResult("EMAIL", recipient, false, "FAILED", "SMTP email delivery failed.");
                }
            }
        }

        if (props.isResendConfigured()) {
            try {
                restClient.post()
                        .uri(props.getResendBaseUrl() + "/emails")
                        .header("Authorization", "Bearer " + props.getResendApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "from", props.getEmailFrom(),
                                "to", List.of(recipient),
                                "subject", subject,
                                "html", html
                        ))
                        .retrieve()
                        .toBodilessEntity();

                log.info("[Email sent via Resend] {} To={}", context, recipient);
                return new NotificationResult("EMAIL", recipient, true, "SENT", "Email sent via Resend.");
            } catch (Exception ex) {
                log.warn("Failed to send Resend email ({}): {}", context, ex.getMessage());
                return new NotificationResult("EMAIL", recipient, false, "FAILED", "Resend email delivery failed.");
            }
        }

        log.info("[Email skipped - set MAIL_USERNAME/MAIL_PASSWORD or RESEND_API_KEY] {} To={}", context, recipient);
        return new NotificationResult("EMAIL", recipient, false, "DISABLED",
                "Email integration not configured (set MAIL_USERNAME/MAIL_PASSWORD or RESEND_API_KEY).");
    }

    public NotificationResult notifyHousekeepingSms(HousekeepingTask task) {
        String recipient = props.getHousekeepingAlertPhone();
        if (recipient == null || recipient.isBlank()) {
            return new NotificationResult("SMS", null, false, "SKIPPED",
                    "Set HOUSEKEEPING_ALERT_PHONE to enable housekeeping SMS alerts.");
        }
        String roomNumber = task.getRoom() != null ? task.getRoom().getRoomNumber() : "-";
        String body = "Housekeeping Task [" + task.getTaskType() + "] for Room " + roomNumber
                + " - Status: " + task.getTaskStatus()
                + (task.getAssignedTo() != null && !task.getAssignedTo().isBlank()
                ? " (Assigned: " + task.getAssignedTo() + ")" : "");
        return sendTwilioSms(recipient, body);
    }

    public NotificationResult notifyReservationSms(Reservation reservation, String eventLabel) {
        String recipient = reservation.getGuest() != null ? reservation.getGuest().getPhone() : null;
        if (recipient == null || recipient.isBlank()) {
            return new NotificationResult("SMS", null, false, "SKIPPED", "Guest has no phone number.");
        }
        String roomNumber = reservation.getRoom() != null ? reservation.getRoom().getRoomNumber() : "-";
        String body = "Reservation " + reservation.getReservationNumber() + " (" + eventLabel + "): "
                + "Room " + roomNumber + ", " + reservation.getCheckInDate()
                + " to " + reservation.getCheckOutDate() + ".";
        return sendTwilioSms(recipient, body);
    }

    private NotificationResult sendTwilioSms(String toPhone, String body) {
        if (!props.isSmsConfigured()) {
            log.info("[SMS skipped - Twilio env vars not set] To={} Body={}", toPhone, body);
            return new NotificationResult("SMS", toPhone, false, "DISABLED",
                    "SMS integration not configured (set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, TWILIO_FROM_NUMBER).");
        }
        try {
            String auth = Base64.getEncoder().encodeToString(
                    (props.getTwilioAccountSid() + ":" + props.getTwilioAuthToken()).getBytes(StandardCharsets.UTF_8));
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("To", toPhone);
            form.add("From", props.getTwilioFromNumber());
            form.add("Body", body);

            restClient.post()
                    .uri(props.getTwilioBaseUrl() + "/2010-04-01/Accounts/" + props.getTwilioAccountSid() + "/Messages.json")
                    .header("Authorization", "Basic " + auth)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();

            log.info("[SMS sent via Twilio] To={}", toPhone);
            return new NotificationResult("SMS", toPhone, true, "SENT", "SMS sent successfully.");
        } catch (Exception ex) {
            log.warn("Failed to send Twilio SMS to {}: {}", toPhone, ex.getMessage());
            return new NotificationResult("SMS", toPhone, false, "FAILED", "SMS delivery failed.");
        }
    }

    private static String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
