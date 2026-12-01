package cc.fascinated.monitor.alert.event;

import java.time.Instant;

/** Per-rule alert counts and the last time it fired. */
public record AlertRuleEventStat(Long ruleId, Long firingCount, Long silencedCount, Instant lastFiredAt) {}
