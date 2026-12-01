package cc.fascinated.monitor.common.mail;

import cc.fascinated.monitor.common.exception.impl.InternalServerException;
import cc.fascinated.monitor.common.util.DurationUtils;
import cc.fascinated.monitor.common.security.MonitorProperties;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Sends the API's transactional mail, such as invites and password resets. */
@Slf4j
@Service
public class MailService {
    private final MonitorMailProperties mailProperties;
    private final MonitorProperties monitorProperties;
    @Nullable
    private final JavaMailSender mailSender;

    public MailService(
            MonitorMailProperties mailProperties,
            MonitorProperties monitorProperties,
            ObjectProvider<JavaMailSender> mailSender
    ) {
        this.mailProperties = mailProperties;
        this.monitorProperties = monitorProperties;
        this.mailSender = mailSender.getIfAvailable();
    }

    /**
     * @param validFor how long the reset link works, so the email text cannot drift from the stored expiry
     */
    public void sendPasswordResetEmail(String to, String token, Duration validFor) {
        String baseUrl = this.monitorProperties.getWebsiteUrl().replaceAll("/+$", "");
        String resetUrl = baseUrl + "/reset-password?token=" + token;

        if (!this.mailProperties.isEnabled() || this.mailSender == null) {
            log.info("Password reset link for {}: {}", to, resetUrl);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(this.mailProperties.getFrom());
        message.setTo(to);
        message.setSubject("Reset your Monitor password");
        message.setText("""
                You requested a password reset for your Monitor account.

                Reset your password using this link (valid for %s):
                %s

                If you did not request this, you can ignore this email.
                """.formatted(DurationUtils.format(validFor), resetUrl));
        this.send(message);
    }

    /** Mails a server invite link to the invitee. */
    public void sendServerInviteEmail(
            String to,
            String token,
            String serverName,
            String invitedByEmail,
            Duration validFor
    ) {
        String baseUrl = this.monitorProperties.getWebsiteUrl().replaceAll("/+$", "");
        String inviteUrl = baseUrl
                + "/invites/accept?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8)
                + "&email="
                + URLEncoder.encode(to, StandardCharsets.UTF_8);

        if (!this.mailProperties.isEnabled() || this.mailSender == null) {
            log.info("Server invite link for {}: {}", to, inviteUrl);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(this.mailProperties.getFrom());
        message.setTo(to);
        message.setSubject("You've been invited to %s on Monitor".formatted(serverName));
        message.setText("""
                %s invited you to join the server "%s" on Monitor.

                Accept the invite using this link (valid for %s):
                %s

                You'll receive viewer access once you accept.
                """.formatted(invitedByEmail, serverName, DurationUtils.format(validFor), inviteUrl));
        this.send(message);
    }

    private void send(SimpleMailMessage message) {
        try {
            this.mailSender.send(message);
        } catch (MailException ex) {
            log.error("Failed to send email to {}", message.getTo(), ex);
            throw new InternalServerException("Failed to send email");
        }
    }
}
