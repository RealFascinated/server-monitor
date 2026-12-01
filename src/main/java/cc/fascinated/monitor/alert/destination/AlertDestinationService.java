package cc.fascinated.monitor.alert.destination;

import cc.fascinated.monitor.alert.model.AlertNotification;
import cc.fascinated.monitor.alert.destination.delivery.AlertDeliveryException;
import cc.fascinated.monitor.alert.destination.delivery.AlertDestinationTargets;
import cc.fascinated.monitor.alert.engine.AlertStateService;
import cc.fascinated.monitor.alert.group.AlertGroupRepository;
import cc.fascinated.monitor.alert.group.AlertGroupRow;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.common.security.EncryptionService;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.config.MonitorProperties;
import cc.fascinated.monitor.user.UserRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** CRUD and test delivery for users' notification destinations. */
@Service
public class AlertDestinationService {
    private final AlertDestinationRepository destinationRepository;
    private final AlertGroupRepository groupRepository;
    private final EncryptionService encryptionService;
    private final MonitorAlertProperties properties;
    private final MonitorProperties monitorProperties;
    private final AlertDestinationTargets targets;
    private final AlertStateService stateService;

    public AlertDestinationService(AlertDestinationRepository destinationRepository, AlertGroupRepository groupRepository,
                                   EncryptionService encryptionService, MonitorAlertProperties properties,
                                   MonitorProperties monitorProperties, AlertDestinationTargets targets,
                                   AlertStateService stateService) {
        this.destinationRepository = destinationRepository;
        this.groupRepository = groupRepository;
        this.encryptionService = encryptionService;
        this.properties = properties;
        this.monitorProperties = monitorProperties;
        this.targets = targets;
        this.stateService = stateService;
    }

    /** The user's destinations. */
    public List<AlertDestinationResponse> list(UserRow user) {
        return this.destinationRepository.findByUserIdOrderByIdAsc(user.getId()).stream().map(this::toResponse).toList();
    }

    /** Creates a destination after validating its target. */
    @Transactional
    public AlertDestinationResponse create(UserRow user, AlertDestinationRequest request) {
        long existing = this.destinationRepository.countByUserId(user.getId());
        if (existing >= this.properties.getMaxDestinationsPerUser()) {
            throw new ConflictException("You can have at most %d alert destinations"
                    .formatted(this.properties.getMaxDestinationsPerUser()));
        }
        String config = validateConfig(request.type(), request.config());
        AlertDestinationRow row = new AlertDestinationRow(user.getId(), request.name().trim(), request.type(),
                this.encryptionService.encrypt(config), Instant.now());
        AlertDestinationRow saved = this.destinationRepository.save(row);
        if (existing == 0) {
            attachToGroupsWithoutDestination(user, saved);
        }
        return toResponse(saved);
    }

    /** Updates a destination's name or target. */
    @Transactional
    public AlertDestinationResponse update(UserRow user, long id, AlertDestinationUpdateRequest request) {
        AlertDestinationRow row = require(user, id);
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new BadRequestException("Name must not be empty");
            }
            row.setName(request.name().trim());
        }
        if (request.config() != null) {
            row.setConfigEncrypted(this.encryptionService.encrypt(validateConfig(row.getType(), request.config())));
        }
        return toResponse(row);
    }

    /** Deletes a destination, refusing while groups still use it unless forced. */
    @Transactional
    public void delete(UserRow user, long id, boolean force) {
        AlertDestinationRow row = require(user, id);
        List<AlertGroupRow> groups = this.groupRepository.findByDestinationId(id);
        if (!groups.isEmpty() && !force) {
            throw new ConflictException("This destination is used by %d alert group(s). Deleting it stops them notifying anyone."
                    .formatted(groups.size()));
        }
        groups.forEach(group -> group.getDestinationIds().remove(id));
        this.destinationRepository.delete(row);
        this.stateService.destinationsChanged(serversOf(groups));
    }

    /** Sends one sample message, without retries, so the user sees a real failure straight away. */
    public void test(UserRow user, long id) {
        AlertDestinationRow row = require(user, id);
        AlertNotification sample = AlertNotification.sample(this.monitorProperties.getWebsiteUrl());
        try {
            row.getType().send(List.of(sample), this.targets.forDestination(row));
        } catch (AlertDeliveryException ex) {
            throw new BadRequestException("The test message could not be delivered: " + ex.getMessage());
        }
    }

    /**
     * A user's first destination is attached to every one of their groups that notifies nobody, so alerts start
     * reaching it without a manual step. Only the servers of those groups have stale cached destinations.
     */
    private void attachToGroupsWithoutDestination(UserRow user, AlertDestinationRow destination) {
        List<AlertGroupRow> groups = this.groupRepository.findByUserIdWithoutDestinations(user.getId());
        groups.forEach(group -> group.getDestinationIds().add(destination.getId()));
        this.stateService.destinationsChanged(serversOf(groups));
    }

    private static Set<Long> serversOf(List<AlertGroupRow> groups) {
        return groups.stream().flatMap(group -> group.getServerIds().stream()).collect(Collectors.toSet());
    }

    private AlertDestinationRow require(UserRow user, long id) {
        return this.destinationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Alert destination not found"));
    }

    private String validateConfig(AlertDestination type, String config) {
        try {
            return type.validateConfig(config.trim(), this.properties);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
    }

    private AlertDestinationResponse toResponse(AlertDestinationRow row) {
        String masked = row.getType().mask(this.encryptionService.decrypt(row.getConfigEncrypted()));
        return AlertDestinationResponse.from(row, masked, this.groupRepository.countByDestinationId(row.getId()));
    }
}
