package cc.fascinated.monitor.auth;

import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.common.mail.MailService;
import cc.fascinated.monitor.user.UserRepository;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.UserUtils;
import cc.fascinated.monitor.user.session.UserSessionRepository;
import cc.fascinated.monitor.common.security.AuthUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Password changes and resets, including the mailed reset links. */
@Service
public class PasswordService {
    private static final int RESET_TOKEN_BYTES = 32;

    /** How long a password reset link stays usable; the email text reports the same duration. */
    public static final Duration RESET_TOKEN_TTL = Duration.ofHours(1);

    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    public PasswordService(
            UserRepository userRepository,
            UserSessionRepository userSessionRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            MailService mailService
    ) {
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
    }

    /** Changes the password after checking the current one and ends the user's other sessions. */
    @Transactional
    public void changePassword(UserRow user, String currentPassword, String newPassword, String currentSessionToken) {
        if (!this.passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new UnauthorizedException("Current password is incorrect");
        }

        user.setPasswordHash(this.passwordEncoder.encode(newPassword));
        this.userRepository.save(user);
        this.userSessionRepository.deleteByUserIdAndTokenHashNot(
                user.getId(),
                AuthUtils.hash(currentSessionToken)
        );
    }

    /** Creates a reset token for the address and mails the link, doing nothing when there is no account. */
    @Transactional
    public void requestPasswordReset(String email) {
        this.userRepository.findByEmailIgnoreCase(UserUtils.normalizeEmail(email)).ifPresent(user -> {
            this.passwordResetTokenRepository.deleteByUserId(user.getId());

            String token = AuthUtils.randomToken(RESET_TOKEN_BYTES);
            Instant now = Instant.now();
            this.passwordResetTokenRepository.save(new PasswordResetTokenRow(
                    user.getId(),
                    AuthUtils.hash(token),
                    now.plus(RESET_TOKEN_TTL),
                    now
            ));
            this.mailService.sendPasswordResetEmail(user.getEmail(), token, RESET_TOKEN_TTL);
        });
    }

    /** Sets a new password from a valid reset token and ends all of the user's sessions. */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetTokenRow resetToken = this.passwordResetTokenRepository
                .findByTokenHashAndExpiresAtAfter(AuthUtils.hash(token), Instant.now())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired reset token"));

        UserRow user = this.userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired reset token"));

        user.setPasswordHash(this.passwordEncoder.encode(newPassword));
        this.userRepository.save(user);
        this.passwordResetTokenRepository.delete(resetToken);
        this.userSessionRepository.deleteByUserId(user.getId());
    }
}
