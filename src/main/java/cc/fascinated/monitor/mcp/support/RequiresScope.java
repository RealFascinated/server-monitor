package cc.fascinated.monitor.mcp.support;

import cc.fascinated.monitor.user.token.ApiTokenScope;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The scope a tool needs. {@code McpScopeEnforcement} refuses calls from tokens without it, and
 * {@code McpToolVisibility} leaves the tool out of {@code tools/list} for them.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RequiresScope {
    /** Scope a tool call needs, checked before the method runs. */
    ApiTokenScope value();
}
