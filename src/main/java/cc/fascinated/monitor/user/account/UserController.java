package cc.fascinated.monitor.user.account;

import cc.fascinated.monitor.common.security.AuthUtils;
import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.auth.PasswordService;
import cc.fascinated.monitor.user.session.SessionService;
import cc.fascinated.monitor.user.session.UserSessionResponse;
import cc.fascinated.monitor.user.UserRow;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints for the signed-in user's account: sessions and password. */
@RestController
@RequestMapping(value = "/v1/user")
public class UserController {
    private final PasswordService passwordService;
    private final SessionService sessionService;

    public UserController(
            PasswordService passwordService,
            SessionService sessionService
    ) {
        this.passwordService = passwordService;
        this.sessionService = sessionService;
    }

    /** The user's active sessions, with the current one marked. */
    @GetMapping(value = "/sessions")
    public List<UserSessionResponse> listSessions(
            @AuthenticatedUser UserRow user,
            HttpServletRequest request
    ) {
        return this.sessionService.listSessions(
                user,
                AuthUtils.sessionToken(request)
        );
    }

    /** Ends every session except the one making the request. */
    @DeleteMapping(value = "/sessions/others")
    public void revokeOtherSessions(
            @AuthenticatedUser UserRow user,
            HttpServletRequest request
    ) {
        this.sessionService.revokeOtherSessions(
                user,
                AuthUtils.sessionToken(request)
        );
    }

    /** Ends one of the user's sessions. */
    @DeleteMapping(value = "/sessions/{sessionId}")
    public void revokeSession(
            @AuthenticatedUser UserRow user,
            HttpServletRequest request,
            @PathVariable long sessionId
    ) {
        this.sessionService.revokeSession(
                user,
                sessionId,
                AuthUtils.sessionToken(request)
        );
    }

    /** Changes the password and ends the user's other sessions. */
    @PatchMapping(value = "/password")
    public void changePassword(
            @AuthenticatedUser UserRow user,
            HttpServletRequest request,
            @Valid @RequestBody ChangePasswordRequest body
    ) {
        this.passwordService.changePassword(
                user,
                body.currentPassword(),
                body.newPassword(),
                AuthUtils.sessionToken(request)
        );
    }
}
