package cc.fascinated.monitor.server;

import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.common.web.Pagination;
import cc.fascinated.monitor.server.access.AuthenticatedServer;
import cc.fascinated.monitor.server.access.ServerAccessService;
import cc.fascinated.monitor.server.access.ServerAccessListResponse;
import cc.fascinated.monitor.server.access.invite.ServerInviteCreatedResponse;
import cc.fascinated.monitor.server.access.invite.ServerMemberInviteRequest;
import cc.fascinated.monitor.server.folder.ServerFolderAssignmentResponse;
import cc.fascinated.monitor.server.folder.UpdateServerFolderRequest;
import cc.fascinated.monitor.server.incident.IncidentResponse;
import cc.fascinated.monitor.server.ingest.IngestBatchRequest;
import cc.fascinated.monitor.server.ingest.IngestBatchResponse;
import cc.fascinated.monitor.server.ingest.IngestRequestFilter;
import cc.fascinated.monitor.server.ingest.IngestServerMetrics;
import cc.fascinated.monitor.server.ingest.IngestTokenResponse;
import cc.fascinated.monitor.server.ingest.ServerIngestService;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Server endpoints: reading, creating, renaming and deleting servers, membership and invites, and the agent's heartbeat and ingest calls.
 */
@RestController
@RequestMapping(value = "/v1/servers")
public class ServerController {

    private final ServerService serverService;
    private final ServerIngestService serverIngestService;
    private final ServerAccessService serverAccessService;
    private final ServerRepository serverRepository;

    public ServerController(ServerService serverService, ServerIngestService serverIngestService,
                            ServerAccessService serverAccessService, ServerRepository serverRepository) {
        this.serverService = serverService;
        this.serverIngestService = serverIngestService;
        this.serverAccessService = serverAccessService;
        this.serverRepository = serverRepository;
    }

    /** Returns one server the caller can see. */
    @GetMapping(value = "/{serverId}")
    public ServerResponse getServer(@AuthenticatedUser UserRow user, @PathVariable long serverId) {
        return this.serverService.getServer(user, serverId);
    }

    /** Returns the status summary of one server. */
    @GetMapping(value = "/{serverId}/status")
    public ServerStatusResponse getServerStatus(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId
    ) {
        return this.serverService.getServerStatus(user, serverId);
    }

    /** One page of the server's incident history. */
    @GetMapping(value = "/{serverId}/incidents")
    public Pagination.Page<IncidentResponse> listIncidents(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @RequestParam int page,
            @RequestParam int count
    ) {
        return this.serverService.listIncidents(user, serverId, page, count);
    }

    /** Creates a server owned by the caller and returns its first ingest token. */
    @PostMapping(value = "/create")
    public CreatedServerResponse createServer(
            @AuthenticatedUser UserRow user,
            @Valid @RequestBody ServerCreateRequest createRequest
    ) {
        return this.serverService.createServer(user, createRequest);
    }

    /** Renames a server. */
    @PostMapping(value = "/{serverId}/rename")
    public ServerResponse renameServer(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @Valid @RequestBody ServerRenameRequest request
    ) {
        return this.serverService.renameServer(user, serverId, request);
    }

    /** Moves a server into a folder, or out of one. */
    @PatchMapping(value = "/{serverId}/folder")
    public ServerFolderAssignmentResponse updateServerFolder(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @Valid @RequestBody UpdateServerFolderRequest request
    ) {
        return this.serverService.updateServerFolder(user, serverId, request);
    }

    /** Deletes a server, its access records and its stored metrics. */
    @DeleteMapping(value = "/{serverId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteServer(@AuthenticatedUser UserRow user, @PathVariable long serverId) {
        this.serverService.deleteServer(user, serverId);
    }

    /** Replaces the server's ingest token, invalidating the old one. */
    @PostMapping(value = "/{serverId}/ingest-token/rotate")
    public IngestTokenResponse rotateIngestToken(@AuthenticatedUser UserRow user, @PathVariable long serverId) {
        return this.serverService.rotateIngestToken(user, serverId);
    }

    /** Members and pending invites of a server. */
    @GetMapping(value = "/{serverId}/members")
    public ServerAccessListResponse listMembers(@AuthenticatedUser UserRow user, @PathVariable long serverId) {
        return this.serverAccessService.listAccess(user, this.serverRepository.findByIdOrThrow(serverId));
    }

    /** Invites a user to the server. */
    @PostMapping(value = "/{serverId}/members/invite")
    public ServerInviteCreatedResponse inviteMember(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @Valid @RequestBody ServerMemberInviteRequest request
    ) {
        return this.serverAccessService.inviteUser(user, this.serverRepository.findByIdOrThrow(serverId), request);
    }

    /** Removes the caller from the server's members. */
    @DeleteMapping(value = "/{serverId}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveServer(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId
    ) {
        this.serverAccessService.leaveServer(user, this.serverRepository.findByIdOrThrow(serverId));
    }

    /** Removes another member from the server. */
    @DeleteMapping(value = "/{serverId}/members/{memberUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @PathVariable long memberUserId
    ) {
        this.serverAccessService.removeMember(user, this.serverRepository.findByIdOrThrow(serverId), memberUserId);
    }

    /** Cancels a pending invite. */
    @DeleteMapping(value = "/{serverId}/invites/{inviteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeInvite(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @PathVariable long inviteId
    ) {
        this.serverAccessService.revokeInvite(user, this.serverRepository.findByIdOrThrow(serverId), inviteId);
    }

    /** Records a heartbeat from the agent, which marks the server online. */
    @PostMapping(value = "/heartbeat")
    public void heartbeat(@AuthenticatedServer ServerRow server) {
        this.serverIngestService.recordHeartbeat(server);
    }

    /** Accepts one metrics sample from the agent. */
    @PostMapping(value = "/ingest")
    public void ingestMetrics(@AuthenticatedServer ServerRow server, @RequestBody IngestServerMetrics metrics,
                              HttpServletRequest request) {
        this.serverIngestService.ingestMetrics(server, metrics, IngestRequestFilter.payloadBytes(request));
    }

    /** Accepts a batch of buffered samples and reports how many were stored. */
    @PostMapping(value = "/ingest/batch")
    public IngestBatchResponse ingestBatch(@AuthenticatedServer ServerRow server, @RequestBody IngestBatchRequest batch,
                                           HttpServletRequest request) {
        return this.serverIngestService.ingestBatch(server, batch, IngestRequestFilter.payloadBytes(request));
    }
}
