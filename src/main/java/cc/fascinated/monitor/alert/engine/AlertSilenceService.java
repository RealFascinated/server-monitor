package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.engine.AlertSeriesStates.StateKey;
import cc.fascinated.monitor.alert.event.AlertEventRepository;
import cc.fascinated.monitor.alert.event.AlertEventRow;
import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.user.UserRow;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Mutes firing alerts until they get worse, keeping the in-memory state and the stored event in step. */
@Service
public class AlertSilenceService {
    private final AlertSeriesStates states;
    private final AlertEventRepository eventRepository;
    private final AlertRuleRepository ruleRepository;

    public AlertSilenceService(AlertSeriesStates states, AlertEventRepository eventRepository,
                               AlertRuleRepository ruleRepository) {
        this.states = states;
        this.eventRepository = eventRepository;
        this.ruleRepository = ruleRepository;
    }

    /**
     * Mutes a firing alert until its value gets worse than it is now, or lifts the mute. Only open events can
     * change; unsilencing one that is not silenced does nothing.
     */
    @Transactional
    public void setSilenced(UserRow user, long eventId, boolean silenced) {
        AlertEventRow event = requireOwnedOpenEvent(user, eventId);
        StateKey key = new StateKey(event.getRuleId(), event.getServerId(), event.getSeriesKey());
        if (silenced) {
            silence(event, key);
        } else {
            unsilence(key);
            this.eventRepository.unsilenceOpenEvent(eventId);
        }
    }

    private void silence(AlertEventRow event, StateKey key) {
        Double baseline = silenceInMemory(key);
        // falls back to the event's recorded peak when nothing in memory is firing for the series
        double value = baseline != null ? baseline : event.getPeakValue();
        if (this.eventRepository.silenceOpenEvent(event.getId(), Instant.now(), value) == 0) {
            throw new ConflictException("That alert is no longer firing");
        }
    }

    @Nullable
    private Double silenceInMemory(StateKey key) {
        TrackedSeries tracked = this.states.get(key);
        if (tracked == null) {
            return null;
        }
        double baseline = tracked.state.worstValue();
        return tracked.state.silence(baseline) ? baseline : null;
    }

    private void unsilence(StateKey key) {
        TrackedSeries tracked = this.states.get(key);
        if (tracked != null) {
            tracked.state.unsilence();
        }
    }

    private AlertEventRow requireOwnedOpenEvent(UserRow user, long eventId) {
        AlertEventRow event = this.eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Alert event not found"));
        this.ruleRepository.findById(event.getRuleId())
                .filter(rule -> rule.getUserId().equals(user.getId()))
                .orElseThrow(() -> new NotFoundException("Alert event not found"));
        if (event.getResolvedAt() != null) {
            throw new ConflictException("That alert is no longer firing");
        }
        return event;
    }
}
