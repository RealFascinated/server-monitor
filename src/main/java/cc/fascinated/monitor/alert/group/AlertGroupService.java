package cc.fascinated.monitor.alert.group;

import cc.fascinated.monitor.alert.destination.AlertDestinationRepository;
import cc.fascinated.monitor.alert.destination.AlertDestinationRow;
import cc.fascinated.monitor.alert.event.AlertEventService;
import cc.fascinated.monitor.alert.engine.AlertStateService;
import cc.fascinated.monitor.alert.event.AlertRuleEventStat;
import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.server.ServerService;
import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.access.role.ServerPermission;
import cc.fascinated.monitor.user.UserRow;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Alert groups: a set of servers that all inherit the rules attached to the group. */
@Service
public class AlertGroupService {
    private final AlertGroupRepository groupRepository;
    private final AlertRuleRepository ruleRepository;
    private final ServerService serverService;
    private final AlertStateService stateService;
    private final MonitorAlertProperties properties;
    private final DefaultAlertRuleSeeder defaultRuleSeeder;
    private final AlertDestinationRepository destinationRepository;
    private final ServerRepository serverRepository;
    private final AlertEventService eventService;

    public AlertGroupService(AlertGroupRepository groupRepository, AlertRuleRepository ruleRepository,
                             ServerService serverService, AlertStateService stateService,
                             MonitorAlertProperties properties, DefaultAlertRuleSeeder defaultRuleSeeder,
                             AlertDestinationRepository destinationRepository, ServerRepository serverRepository,
                             AlertEventService eventService) {
        this.serverRepository = serverRepository;
        this.eventService = eventService;
        this.defaultRuleSeeder = defaultRuleSeeder;
        this.destinationRepository = destinationRepository;
        this.groupRepository = groupRepository;
        this.ruleRepository = ruleRepository;
        this.serverService = serverService;
        this.stateService = stateService;
        this.properties = properties;
    }

    /** The user's groups, or just one when an id is given. */
    @Transactional(readOnly = true)
    public List<AlertGroupResponse> list(UserRow user, @Nullable Long groupId) {
        if (groupId != null) {
            return List.of(get(user, groupId));
        }
        return toResponses(this.groupRepository.findByUserIdOrderByIdAsc(user.getId()));
    }

    /** One of the user's groups. */
    @Transactional(readOnly = true)
    public AlertGroupResponse get(UserRow user, long id) {
        return toResponses(List.of(require(user, id))).getFirst();
    }

    /** Creates a group, optionally seeded with the default rules. */
    @Transactional
    public AlertGroupResponse create(UserRow user, AlertGroupRequest request) {
        if (this.groupRepository.countByUserId(user.getId()) >= this.properties.getMaxGroupsPerUser()) {
            throw new ConflictException("You can have at most %d alert groups".formatted(this.properties.getMaxGroupsPerUser()));
        }
        boolean addDefaults = Boolean.TRUE.equals(request.addDefaultRules());
        if (addDefaults && this.ruleRepository.countByUserId(user.getId()) + this.defaultRuleSeeder.defaultRuleCount()
                > this.properties.getMaxRulesPerUser()) {
            throw new ConflictException("Adding the default alerts would exceed the limit of %d alert rules"
                    .formatted(this.properties.getMaxRulesPerUser()));
        }
        AlertGroupRow row = new AlertGroupRow(user.getId(), request.name().trim(),
                Boolean.TRUE.equals(request.autoAddServers()), Instant.now());
        row.getServerIds().addAll(requireServers(user, request.serverIds()));
        row.getDestinationIds().addAll(requireDestinations(user, request.destinationIds()));
        AlertGroupRow saved = this.groupRepository.save(row);
        if (addDefaults) {
            this.defaultRuleSeeder.addTo(user.getId(), saved.getId());
        }
        this.stateService.groupChanged(saved, false);
        return toResponses(List.of(saved)).getFirst();
    }

    /** Updates a group's name, servers, destinations or auto-add flag. */
    @Transactional
    public AlertGroupResponse update(UserRow user, long id, AlertGroupUpdateRequest request) {
        AlertGroupRow row = require(user, id);
        if (request.name() != null) {
            row.setName(request.name().trim());
        }
        if (request.autoAddServers() != null) {
            row.setAutoAddServers(request.autoAddServers());
        }
        if (request.serverIds() != null) {
            replaceServers(user, row, requireServers(user, request.serverIds()));
        }
        if (request.destinationIds() != null) {
            Set<Long> destinations = requireDestinations(user, request.destinationIds());
            row.getDestinationIds().retainAll(destinations);
            row.getDestinationIds().addAll(destinations);
        }
        boolean disabled = Boolean.FALSE.equals(request.enabled()) && row.isEnabled();
        if (request.enabled() != null) {
            row.setEnabled(request.enabled());
        }
        // servers that joined or left were already handled by replaceServers; this covers destinations and enabling
        this.stateService.groupChanged(row, disabled);
        return toResponses(List.of(row)).getFirst();
    }

    /**
     * Adds and removes members in one transaction, leaving the others untouched. Only the added servers need
     * metrics access; a server already in the group or absent from it is a no-op.
     */
    @Transactional
    public AlertGroupResponse changeServers(UserRow user, long id, Collection<Long> add, Collection<Long> remove) {
        AlertGroupRow row = require(user, id);
        Set<Long> next = new HashSet<>(row.getServerIds());
        next.addAll(requireServers(user, add));
        next.removeAll(remove);
        replaceServers(user, row, next);
        this.stateService.groupChanged(row, false);
        return toResponses(List.of(row)).getFirst();
    }

    /** Deletes a group and closes the alerts its rules had open. */
    @Transactional
    public void delete(UserRow user, long id) {
        AlertGroupRow row = require(user, id);
        if (row.isDefaultGroup()) {
            throw new ConflictException("The default alert group cannot be deleted");
        }
        this.stateService.groupChanged(row, true);
        this.groupRepository.delete(row);
    }

    AlertGroupRow require(UserRow user, long id) {
        return this.groupRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Alert group not found"));
    }

    private void replaceServers(UserRow user, AlertGroupRow row, Set<Long> next) {
        Set<Long> removed = new HashSet<>(row.getServerIds());
        removed.removeAll(next);
        Set<Long> added = new HashSet<>(next);
        added.removeAll(row.getServerIds());
        List<Long> ruleIds = removed.isEmpty() ? List.of() : this.ruleRepository.findIdsByGroupIds(List.of(row.getId()));
        row.getServerIds().removeAll(removed);
        row.getServerIds().addAll(added);
        Set<Long> changed = new HashSet<>(removed);
        changed.addAll(added);
        this.stateService.membershipChanged(changed, ruleIds);
    }

    private Set<Long> requireDestinations(UserRow user, @Nullable Collection<Long> destinationIds) {
        Set<Long> result = new HashSet<>();
        if (destinationIds != null) {
            for (Long destinationId : destinationIds) {
                result.add(this.destinationRepository.findByIdAndUserId(destinationId, user.getId())
                        .orElseThrow(() -> new BadRequestException("Choose one of your own alert destinations")).getId());
            }
        }
        return result;
    }

    /** Every server must be one the caller can view metrics for. */
    private Set<Long> requireServers(UserRow user, @Nullable Collection<Long> serverIds) {
        Set<Long> result = new HashSet<>();
        if (serverIds != null) {
            for (Long serverId : serverIds) {
                result.add(this.serverService.requireServer(user, serverId, ServerPermission.VIEW_METRICS).getId());
            }
        }
        return result;
    }

    private List<AlertGroupResponse> toResponses(List<AlertGroupRow> groups) {
        if (groups.isEmpty()) {
            return List.of();
        }
        Set<Long> serverIds = groups.stream().flatMap(group -> group.getServerIds().stream()).collect(Collectors.toSet());
        Map<Long, String> serverNames = serverNames(serverIds);
        Map<Long, String> destinationNames = destinationNames(groups.stream()
                .flatMap(group -> group.getDestinationIds().stream()).collect(Collectors.toSet()));
        List<AlertRuleRow> rules = this.ruleRepository.findByGroupIdIn(groups.stream().map(AlertGroupRow::getId).toList());
        Map<Long, AlertRuleEventStat> statsByRule = this.eventService.ruleStats(rules.stream().map(AlertRuleRow::getId).toList());
        Map<Long, List<AlertRuleRow>> rulesByGroup = rules.stream().collect(Collectors.groupingBy(AlertRuleRow::getGroupId));
        return groups.stream().map(group -> {
            List<AlertRuleRow> groupRules = rulesByGroup.getOrDefault(group.getId(), List.of());
            long firing = groupRules.stream().mapToLong(rule -> statsByRule.containsKey(rule.getId()) ? statsByRule.get(rule.getId()).firingCount() : 0L).sum();
            List<AlertGroupResponse.GroupServer> servers = group.getServerIds().stream()
                    .filter(serverNames::containsKey)
                    .map(id -> new AlertGroupResponse.GroupServer(id, serverNames.get(id)))
                    .sorted(Comparator.comparing(AlertGroupResponse.GroupServer::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            List<AlertGroupResponse.GroupDestination> destinations = group.getDestinationIds().stream()
                    .filter(destinationNames::containsKey)
                    .map(id -> new AlertGroupResponse.GroupDestination(id, destinationNames.get(id)))
                    .sorted(Comparator.comparing(AlertGroupResponse.GroupDestination::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            return AlertGroupResponse.from(group, destinations, servers,
                    groupRules.size(), firing);
        }).toList();
    }

    private Map<Long, String> serverNames(Collection<Long> serverIds) {
        return this.serverRepository.findAllById(serverIds).stream()
                .collect(Collectors.toMap(ServerRow::getId, ServerRow::getServerName));
    }

    private Map<Long, String> destinationNames(Collection<Long> destinationIds) {
        return this.destinationRepository.findAllById(destinationIds).stream()
                .collect(Collectors.toMap(AlertDestinationRow::getId, AlertDestinationRow::getName));
    }
}
