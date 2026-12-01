package cc.fascinated.monitor.server.access;

import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.server.access.invite.ServerInviteAcceptRequest;
import cc.fascinated.monitor.server.access.invite.ServerInvitePreviewResponse;
import cc.fascinated.monitor.server.access.invite.UserPendingInviteResponse;
import cc.fascinated.monitor.server.access.member.ServerMemberResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in user's server invites: the ones waiting for them, previewing by token and accepting. */
@RestController
@RequestMapping(value = "/v1/user/invites")
public class UserInviteController {
    private final ServerAccessService serverAccessService;

    /**
     * Creates the controller around the access service.
     */
    public UserInviteController(ServerAccessService serverAccessService) {
        this.serverAccessService = serverAccessService;
    }

    /** Server invites waiting for the user. */
    @GetMapping
    public List<UserPendingInviteResponse> listInvites(@AuthenticatedUser UserRow user) {
        return this.serverAccessService.listPendingInvites(user);
    }

    /** Preview of an invite from its token. */
    @GetMapping(value = "/preview")
    public ServerInvitePreviewResponse previewInvite(
            @AuthenticatedUser UserRow user,
            @RequestParam String token
    ) {
        return this.serverAccessService.previewInvite(token);
    }

    /** Accepts an invite by its token. */
    @PostMapping(value = "/accept")
    public ServerMemberResponse acceptInvite(
            @AuthenticatedUser UserRow user,
            @Valid @RequestBody ServerInviteAcceptRequest request
    ) {
        return this.serverAccessService.acceptInvite(user, request.token());
    }

    /** Accepts an invite from the user's pending list. */
    @PostMapping(value = "/{inviteId}/accept")
    public ServerMemberResponse acceptInviteById(
            @AuthenticatedUser UserRow user,
            @PathVariable long inviteId
    ) {
        return this.serverAccessService.acceptInviteById(user, inviteId);
    }
}
