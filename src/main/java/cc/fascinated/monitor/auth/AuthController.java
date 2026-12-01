package cc.fascinated.monitor.auth;

import cc.fascinated.monitor.user.UserResponse;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.session.SessionService;
import cc.fascinated.monitor.common.security.AuthUtils;
import cc.fascinated.monitor.user.session.AuthTokenResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** Authentication endpoints: register, log in, log out, the current user and password reset. */
@RestController
@RequestMapping(value = "/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final PasswordService passwordService;
    private final SessionService sessionService;

    public AuthController(
            AuthService authService,
            PasswordService passwordService,
            SessionService sessionService
    ) {
        this.authService = authService;
        this.passwordService = passwordService;
        this.sessionService = sessionService;
    }

    /** Creates an account and returns a session token. */
    @PostMapping(value = "/register")
    public AuthTokenResponse register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest
    ) {
        return this.authService.register(request, httpRequest);
    }

    /** Checks the credentials and returns a session token. */
    @PostMapping(value = "/login")
    public AuthTokenResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return this.authService.login(request, httpRequest);
    }

    /** Ends the session the request carries. */
    @PostMapping(value = "/logout")
    public void logout(HttpServletRequest request) {
        this.sessionService.logout(AuthUtils.sessionToken(request));
    }

    /** The signed-in user. */
    @GetMapping(value = "/@me")
    public UserResponse me(@AuthenticatedUser UserRow user) {
        return UserResponse.from(user);
    }

    /** Mails a password reset link when the address has an account. */
    @PostMapping(value = "/forgot-password")
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        this.passwordService.requestPasswordReset(request.email());
    }

    /** Sets a new password from a reset token and ends the user's other sessions. */
    @PostMapping(value = "/reset-password")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        this.passwordService.resetPassword(request.token(), request.password());
    }
}
