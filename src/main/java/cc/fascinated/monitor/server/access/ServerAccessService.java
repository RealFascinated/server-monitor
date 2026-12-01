package cc.fascinated.monitor.server.access;

import org.springframework.context.ApplicationEventPublisher;
import cc.fascinated.monitor.server.event.ServerMemberRemovedEvent;
import cc.fascinated.monitor.server.event.ServerMemberAddedEvent;
import cc.fascinated.monitor.common.security.AuthUtils;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.ForbiddenException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.common.mail.MailService;
import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.user.UserRepository;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.server.access.invite.PendingInviteResponse;
import cc.fascinated.monitor.server.access.invite.ServerInviteCreatedResponse;
import cc.fascinated.monitor.server.access.invite.ServerInvitePreviewResponse;
import cc.fascinated.monitor.server.access.invite.ServerInviteRepository;
import cc.fascinated.monitor.server.access.invite.ServerInviteRow;
import cc.fascinated.monitor.server.access.invite.ServerMemberInviteRequest;
import cc.fascinated.monitor.server.access.invite.UserPendingInviteResponse;
import cc.fascinated.monitor.server.access.member.ServerMemberEntryResponse;
import cc.fascinated.monitor.server.access.member.ServerMemberRepository;
import cc.fascinated.monitor.server.access.member.ServerMemberResponse;
import cc.fascinated.monitor.server.access.member.ServerMemberRow;
import cc.fascinated.monitor.server.access.role.ServerPermission;
import cc.fascinated.monitor.server.access.role.ServerRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Server membership: roles and permissions, invites, and the rules for joining and leaving. */
@Service
public class ServerAccessService {
    private static final int INVITE_TOKEN_BYTES = 32;

    /** How long an invite link stays usable; the email text reports the same duration. */
    public static final Duration INVITE_TTL = Duration.ofDays(7);

    private final ServerMemberRepository serverMemberRepository;
    private final ServerInviteRepository serverInviteRepository;
    private final ServerRepository serverRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final ApplicationEventPublisher eventPublisher;

    public ServerAccessService(ServerMemberRepository serverMemberRepository,
                               ServerInviteRepository serverInviteRepository,
                               ServerRepository serverRepository,
                               UserRepository userRepository,
                               MailService mailService,
                               ApplicationEventPublisher eventPublisher) {
        this.serverMemberRepository = serverMemberRepository;
        this.serverInviteRepository = serverInviteRepository;
        this.serverRepository = serverRepository;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.eventPublisher = eventPublisher;
    }

    /** The user's role on a server, empty when they are not a member. */
    public Optional<ServerRole> findRole(long serverId, long userId) {
        return this.serverMemberRepository.findByServerIdAndUserId(serverId, userId)
                .map(ServerMemberRow::getRole);
    }

    /** Every server the user belongs to, mapped to their role there. */
    public Map<Long, ServerRole> findRolesByUserId(long userId) {
        return this.serverMemberRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(
                        ServerMemberRow::getServerId,
                        ServerMemberRow::getRole
                ));
    }

    /** Ids of the servers the user is a member of. */
    public List<Long> findAccessibleServerIds(long userId) {
        return this.serverMemberRepository.findServerIdsByUserId(userId);
    }

    /** Fails the request unless the user's role on the server grants the permission. */
    public void requirePermission(UserRow user, ServerRow server, ServerPermission permission) {
        ServerRole role = findRole(server.getId(), user.getId()).orElse(null);
        if (role == null || !role.has(permission)) {
            throw new ForbiddenException("You do not have permission to perform this action");
        }
    }

    /** True when the user's role on the server grants the permission. */
    public boolean hasPermission(long serverId, long userId, ServerPermission permission) {
        return findRole(serverId, userId).map(role -> role.has(permission)).orElse(false);
    }

    /** The user who owns the server, failing when the owner row is missing. */
    public UserRow getOwnerUser(ServerRow server) {
        ServerMemberRow ownerMember = this.serverMemberRepository.findByServerIdAndRole(server.getId(), ServerRole.OWNER)
                .orElseThrow(() -> new NotFoundException("Server owner not found"));
        return this.userRepository.findById(ownerMember.getUserId())
                .orElseThrow(() -> new NotFoundException("Server owner not found"));
    }

    /** Adds the user as the server's owner and seeds their alert state. */
    @Transactional
    public void addOwner(long serverId, long userId, Instant joinedAt) {
        this.serverMemberRepository.save(new ServerMemberRow(serverId, userId, ServerRole.OWNER, joinedAt));
        this.eventPublisher.publishEvent(new ServerMemberAddedEvent(serverId, userId));
    }

    /** Owner, members and pending invites of a server, for callers allowed to list members. */
    public ServerAccessListResponse listAccess(UserRow user, ServerRow server) {
        requirePermission(user, server, ServerPermission.LIST_MEMBERS);

        UserRow ownerUser = getOwnerUser(server);

        List<ServerMemberRow> members = this.serverMemberRepository.findByServerId(server.getId()).stream()
                .filter(member -> member.getRole().isRemovable())
                .toList();
        Map<Long, UserRow> usersById = loadUsers(members.stream().map(ServerMemberRow::getUserId).toList());

        List<ServerMemberEntryResponse> memberResponses = members.stream()
                .map(member -> ServerMemberEntryResponse.from(member, usersById.get(member.getUserId())))
                .toList();

        List<PendingInviteResponse> pendingInvites = hasPermission(server.getId(), user.getId(), ServerPermission.LIST_INVITES)
                ? this.serverInviteRepository.findByServerId(server.getId()).stream()
                        .map(PendingInviteResponse::from)
                        .toList()
                : List.of();

        return new ServerAccessListResponse(
                ServerAccessUserResponse.from(ownerUser),
                memberResponses,
                pendingInvites
        );
    }

    /** Creates an invite for an email address and mails the join link. */
    @Transactional
    public ServerInviteCreatedResponse inviteUser(UserRow user, ServerRow server, ServerMemberInviteRequest request) {
        requirePermission(user, server, ServerPermission.INVITE_MEMBERS);

        String email = UserRow.normalizeEmail(request.email());
        UserRow ownerUser = getOwnerUser(server);

        if (email.equalsIgnoreCase(ownerUser.getEmail())) {
            throw new ConflictException("The server owner already has access");
        }

        this.userRepository.findByEmailIgnoreCase(email).ifPresent(existingUser -> {
            if (this.serverMemberRepository.existsByServerIdAndUserId(server.getId(), existingUser.getId())) {
                throw new ConflictException("This user already has access to the server");
            }
        });

        this.serverInviteRepository.deleteExpired(server.getId(), email, Instant.now());
        if (this.serverInviteRepository.existsByServerIdAndEmailIgnoreCase(server.getId(), email)) {
            throw new ConflictException("A pending invite already exists for this email");
        }

        String token = AuthUtils.randomToken(INVITE_TOKEN_BYTES);
        Instant now = Instant.now();
        ServerInviteRow invite = this.serverInviteRepository.save(new ServerInviteRow(
                server.getId(),
                email,
                ServerRole.VIEWER,
                AuthUtils.hash(token),
                user.getId(),
                now.plus(INVITE_TTL),
                now
        ));

        this.mailService.sendServerInviteEmail(
                email,
                token,
                server.getServerName(),
                user.getEmail(),
                INVITE_TTL
        );

        return ServerInviteCreatedResponse.from(invite, token);
    }

    /** Removes a member, refusing to remove the owner. */
    @Transactional
    public void removeMember(UserRow user, ServerRow server, long memberUserId) {
        requirePermission(user, server, ServerPermission.REMOVE_MEMBERS);

        if (findRole(server.getId(), memberUserId).map(role -> !role.isRemovable()).orElse(false)) {
            throw new ConflictException("Cannot remove the server owner");
        }

        if (!this.serverMemberRepository.existsByServerIdAndUserId(server.getId(), memberUserId)) {
            throw new NotFoundException("Member not found on this server");
        }

        this.serverMemberRepository.deleteByServerIdAndUserId(server.getId(), memberUserId);
        this.eventPublisher.publishEvent(new ServerMemberRemovedEvent(server.getId(), memberUserId));
    }

    /** Removes the caller from the server's members. */
    @Transactional
    public void leaveServer(UserRow user, ServerRow server) {
        requirePermission(user, server, ServerPermission.LEAVE_SERVER);
        this.serverMemberRepository.deleteByServerIdAndUserId(server.getId(), user.getId());
        this.eventPublisher.publishEvent(new ServerMemberRemovedEvent(server.getId(), user.getId()));
    }

    /** Deletes a pending invite that belongs to this server. */
    @Transactional
    public void revokeInvite(UserRow user, ServerRow server, long inviteId) {
        requirePermission(user, server, ServerPermission.REVOKE_INVITES);

        ServerInviteRow invite = this.serverInviteRepository.findById(inviteId)
                .filter(row -> row.getServerId().equals(server.getId()))
                .orElseThrow(() -> new NotFoundException("Invite not found"));

        this.serverInviteRepository.delete(invite);
    }

    /** Invites addressed to the user that have not expired. */
    public List<UserPendingInviteResponse> listPendingInvites(UserRow user) {
        List<ServerInviteRow> invites = this.serverInviteRepository.findByEmailIgnoreCaseAndExpiresAtAfter(
                user.getEmail(),
                Instant.now()
        );
        if (invites.isEmpty()) {
            return List.of();
        }

        Map<Long, ServerRow> serversById = this.serverRepository.findAllById(
                invites.stream().map(ServerInviteRow::getServerId).toList()
        ).stream().collect(Collectors.toMap(ServerRow::getId, Function.identity()));

        Map<Long, UserRow> invitersById = loadUsers(
                invites.stream().map(ServerInviteRow::getInvitedById).toList()
        );

        return invites.stream()
                .map(invite -> {
                    ServerRow server = serversById.get(invite.getServerId());
                    if (server == null) {
                        throw new NotFoundException("Server \"%s\" not found".formatted(invite.getServerId()));
                    }
                    UserRow invitedBy = invitersById.get(invite.getInvitedById());
                    if (invitedBy == null) {
                        throw new NotFoundException("Inviting user not found");
                    }
                    return UserPendingInviteResponse.from(invite, server, invitedBy);
                })
                .toList();
    }

    /** Public preview of an invite from its token, shown before the invitee signs in. */
    public ServerInvitePreviewResponse previewInvite(String token) {
        ServerInviteRow invite = this.serverInviteRepository
                .findByTokenHashAndExpiresAtAfter(AuthUtils.hash(token), Instant.now())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired invite"));

        ServerRow server = this.serverRepository.findById(invite.getServerId())
                .orElseThrow(() -> new NotFoundException("Server \"%s\" not found".formatted(invite.getServerId())));

        UserRow invitedBy = this.userRepository.findById(invite.getInvitedById())
                .orElseThrow(() -> new NotFoundException("Inviting user not found"));

        return ServerInvitePreviewResponse.from(invite, server, invitedBy);
    }

    /** Accepts an invite by its token and adds the user as a member. */
    @Transactional
    public ServerMemberResponse acceptInvite(UserRow user, String token) {
        ServerInviteRow invite = this.serverInviteRepository
                .findByTokenHashAndExpiresAtAfter(AuthUtils.hash(token), Instant.now())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired invite"));

        return fulfillInvite(user, invite);
    }

    /** Accepts an invite the user picked from their pending list. */
    @Transactional
    public ServerMemberResponse acceptInviteById(UserRow user, long inviteId) {
        ServerInviteRow invite = this.serverInviteRepository.findById(inviteId)
                .orElseThrow(() -> new NotFoundException("Invite not found"));

        if (!invite.getExpiresAt().isAfter(Instant.now())) {
            throw new UnauthorizedException("Invalid or expired invite");
        }

        return fulfillInvite(user, invite);
    }

    private ServerMemberResponse fulfillInvite(UserRow user, ServerInviteRow invite) {
        if (!invite.getEmail().equalsIgnoreCase(user.getEmail())) {
            throw new ForbiddenException("This invite was sent to a different email");
        }

        if (this.serverMemberRepository.existsByServerIdAndUserId(invite.getServerId(), user.getId())) {
            throw new ConflictException("You already have access to this server");
        }

        long serverId = invite.getServerId();
        Instant now = Instant.now();
        ServerMemberRow member = this.serverMemberRepository.save(new ServerMemberRow(
                serverId,
                user.getId(),
                invite.getRole(),
                now
        ));
        this.serverInviteRepository.delete(invite);
        this.eventPublisher.publishEvent(new ServerMemberAddedEvent(serverId, user.getId()));

        ServerRow server = this.serverRepository.findById(serverId)
                .orElseThrow(() -> new NotFoundException("Server \"%s\" not found".formatted(serverId)));

        return ServerMemberResponse.from(server, member);
    }

    private Map<Long, UserRow> loadUsers(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return this.userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserRow::getId, Function.identity()));
    }
}
