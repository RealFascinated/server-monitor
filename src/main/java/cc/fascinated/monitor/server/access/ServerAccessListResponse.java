package cc.fascinated.monitor.server.access;

import cc.fascinated.monitor.server.access.invite.PendingInviteResponse;
import cc.fascinated.monitor.server.access.member.ServerMemberEntryResponse;
import java.util.List;

/** Who can see a server: its owner, its other members and its pending invites. */
public record ServerAccessListResponse(
        ServerAccessUserResponse owner,
        List<ServerMemberEntryResponse> members,
        List<PendingInviteResponse> pendingInvites
) {}
