package cc.fascinated.monitor.user.session;

import cc.fascinated.monitor.common.security.AuthUtils;
import cc.fascinated.monitor.common.client.ClientInfo;
import cc.fascinated.monitor.common.client.MaxMindService;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.common.security.EncryptionService;
import cc.fascinated.monitor.common.web.UserAgentUtils;
import cc.fascinated.monitor.user.UserRepository;
import cc.fascinated.monitor.user.UserRow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Creates, validates and revokes the session tokens clients sign in with. */
@Slf4j
@Service
public class SessionService {
    private static final int SESSION_TOKEN_BYTES = 32;
    private static final long SESSION_DURATION_DAYS = 30;

    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final EncryptionService encryptionService;
    private final MaxMindService maxMindService;

    public SessionService(
            UserRepository userRepository,
            UserSessionRepository userSessionRepository,
            EncryptionService encryptionService,
            MaxMindService maxMindService
    ) {
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.encryptionService = encryptionService;
        this.maxMindService = maxMindService;
    }

    /** Hourly sweep that drops sessions past their expiry. */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void deleteExpiredSessions() {
        long deleted = this.userSessionRepository.deleteByExpiresAtLessThanEqual(Instant.now());
        if (deleted > 0) {
            log.info("Deleted {} expired session(s)", deleted);
        }
    }

    /** Opens a session for the user and returns its token and expiry. */
    @Transactional
    public AuthTokenResponse createSession(UserRow user, ClientInfo clientInfo) {
        String token = AuthUtils.randomToken(SESSION_TOKEN_BYTES);
        Instant now = Instant.now();
        Instant expiresAt = now.plus(SESSION_DURATION_DAYS, ChronoUnit.DAYS);
        this.userSessionRepository.save(new UserSessionRow(
                user.getId(),
                AuthUtils.hash(token),
                expiresAt,
                now,
                clientInfo.ipEncrypted(),
                clientInfo.userAgent()
        ));
        return new AuthTokenResponse(token, expiresAt);
    }

    /** Resolves the user behind a bearer header, failing when the session is invalid or expired. */
    public UserRow authenticate(String authorizationHeader) {
        return authenticateToken(AuthUtils.extractBearerValue(authorizationHeader));
    }

    /** Resolves the user behind a raw session token. */
    public UserRow authenticateToken(String token) {
        UserSessionRow session = this.userSessionRepository
                .findByTokenHashAndExpiresAtAfter(AuthUtils.hash(token), Instant.now())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired session"));
        return this.userRepository.findById(session.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired session"));
    }

    /** Ends the session with this token. */
    @Transactional
    public void logout(String sessionToken) {
        this.userSessionRepository.deleteByTokenHash(AuthUtils.hash(sessionToken));
    }

    /** The user's active sessions, newest first, marking the one making the request. */
    public List<UserSessionResponse> listSessions(UserRow user, String currentSessionToken) {
        String currentTokenHash = AuthUtils.hash(currentSessionToken);
        Instant now = Instant.now();
        return this.userSessionRepository
                .findByUserIdAndExpiresAtAfterOrderByCreatedAtDesc(user.getId(), now)
                .stream()
                .map(session -> toResponse(
                        session,
                        session.getTokenHash().equals(currentTokenHash)
                ))
                .toList();
    }

    private UserSessionResponse toResponse(UserSessionRow session, boolean current) {
        return new UserSessionResponse(
                session.getId(),
                session.getCreatedAt(),
                session.getExpiresAt(),
                current,
                UserAgentUtils.formatDeviceLabel(session.getUserAgent()),
                resolveLocationLabel(session.getIpEncrypted())
        );
    }

    private String resolveLocationLabel(String ipEncrypted) {
        if (ipEncrypted == null || ipEncrypted.isBlank()) {
            return null;
        }
        return this.maxMindService.formatLocation(this.encryptionService.decrypt(ipEncrypted)).orElse(null);
    }

    /** Ends one of the user's sessions, refusing the current one. */
    @Transactional
    public void revokeSession(UserRow user, long sessionId, String currentSessionToken) {
        UserSessionRow session = this.userSessionRepository
                .findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new NotFoundException("Session not found"));

        if (session.getTokenHash().equals(AuthUtils.hash(currentSessionToken))) {
            throw new BadRequestException("Cannot revoke the current session");
        }

        this.userSessionRepository.delete(session);
    }

    /** Ends every session of the user except the current one. */
    @Transactional
    public void revokeOtherSessions(UserRow user, String currentSessionToken) {
        this.userSessionRepository.deleteByUserIdAndTokenHashNot(
                user.getId(),
                AuthUtils.hash(currentSessionToken)
        );
    }
}
