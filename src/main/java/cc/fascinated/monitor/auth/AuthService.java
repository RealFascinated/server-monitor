package cc.fascinated.monitor.auth;

import org.springframework.context.ApplicationEventPublisher;
import cc.fascinated.monitor.user.UserRegisteredEvent;
import cc.fascinated.monitor.common.client.ClientInfoService;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.ForbiddenException;
import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.preference.PreferenceStore;
import cc.fascinated.monitor.settings.SettingsService;
import cc.fascinated.monitor.user.UserRepository;
import cc.fascinated.monitor.user.UserRole;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.UserUtils;
import cc.fascinated.monitor.user.session.SessionService;
import cc.fascinated.monitor.user.session.AuthTokenResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Accounts and sessions: registration, login and the session token each returns. */
@Service
public class AuthService {
    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final ClientInfoService clientInfoService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final PreferenceStore preferenceStore;

    public AuthService(
            UserRepository userRepository,
            SessionService sessionService,
            ClientInfoService clientInfoService,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher,
            PreferenceStore preferenceStore
    ) {
        this.userRepository = userRepository;
        this.sessionService = sessionService;
        this.clientInfoService = clientInfoService;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.preferenceStore = preferenceStore;
    }

    /** Creates the account, seeds its default alert group and returns a session token. */
    @Transactional
    public AuthTokenResponse register(RegisterRequest request, HttpServletRequest httpRequest) {
        if (!isRegistrationEnabled() && this.userRepository.count() > 0) {
            throw new ForbiddenException("Registration is disabled");
        }

        String email = UserUtils.normalizeEmail(request.email());
        if (this.userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        Instant now = Instant.now();
        UserRow user = this.userRepository.save(new UserRow(
                email,
                this.userRepository.count() == 0 ? UserRole.ADMIN : UserRole.USER,
                this.passwordEncoder.encode(request.password()),
                now
        ));
        this.eventPublisher.publishEvent(new UserRegisteredEvent(user.getId()));
        return this.sessionService.createSession(user, this.clientInfoService.capture(httpRequest));
    }

    private boolean isRegistrationEnabled() {
        SettingsService.Settings setting = SettingsService.Settings.REGISTRATION_ENABLED;
        return (boolean) this.preferenceStore.get(setting.getKey(), setting.getDefaultValue());
    }

    /** Checks the password and opens a session. */
    @Transactional
    public AuthTokenResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String email = UserUtils.normalizeEmail(request.email());
        UserRow user = this.userRepository.findByEmailIgnoreCase(email)
                .filter(candidate -> this.passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return this.sessionService.createSession(user, this.clientInfoService.capture(httpRequest));
    }
}
