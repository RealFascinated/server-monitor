package cc.fascinated.monitor.server.incident;

import cc.fascinated.monitor.common.web.Pagination;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Opens and resolves server outages and pages through incident history. */
@Service
public class IncidentService {
    private final IncidentRepository incidentRepository;

    public IncidentService(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    /** Opens an incident unless one is already open for the server. */
    @Transactional
    public void openOutage(long serverId, Instant startedAt) {
        if (this.incidentRepository.findByServerIdAndResolvedAtIsNull(serverId).isPresent()) {
            return;
        }
        this.incidentRepository.save(new IncidentRow(serverId, startedAt, Instant.now()));
    }

    /** Closes the server's open incident at the given time. */
    @Transactional
    public void resolveOpenOutage(long serverId, Instant resolvedAt) {
        this.incidentRepository.findByServerIdAndResolvedAtIsNull(serverId)
                .ifPresent(incident -> incident.setResolvedAt(resolvedAt));
    }

    /** One page of the server's incidents, newest first. */
    public Pagination.Page<IncidentResponse> listIncidents(long serverId, int page, int count) {
        Pagination.requirePageSize(count);
        long total = this.incidentRepository.countByServerId(serverId);
        return new Pagination<IncidentResponse>(count, total)
                .getPage(page, callback -> this.incidentRepository
                        .findByServerIdOrderByStartedAtDesc(
                                serverId,
                                PageRequest.of(callback.skip() / callback.limit(), callback.limit()))
                        .stream()
                        .map(IncidentResponse::from)
                        .toList());
    }
}
