package cc.fascinated.monitor.alert.rule;

import org.jetbrains.annotations.Nullable;

/**
 * Narrows a rule listing.
 *
 * @param groupId only rules in this group
 * @param ruleId  only this rule, as a one-element list; wins over {@code groupId}
 */
public record AlertRuleFilter(@Nullable Long groupId, @Nullable Long ruleId) {}
