package cc.fascinated.monitor.mcp.support;

import cc.fascinated.monitor.user.token.ApiTokenScope;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The scope a tool needs. {@code McpToolVisibility} uses it to leave tools out of {@code tools/list} for tokens that
 * could not run them. It does not enforce anything: the tool still calls {@link McpAuth#require} with the same scope.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RequiresScope {
    /** Scope a tool call needs, checked before the method runs. */
    ApiTokenScope value();
}
