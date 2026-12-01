package cc.fascinated.monitor.mcp.support;

import cc.fascinated.monitor.common.exception.impl.UnauthorizedException;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenPrincipal;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Resolves the caller of an MCP tool. {@code McpAuthFilter} authenticates the HTTP request and the transport copies
 * the principal into the {@link McpTransportContext} handed to each tool, so nothing depends on the request thread.
 */
@Component
public class McpAuth {
    public static final String PRINCIPAL_KEY = "monitor.apiTokenPrincipal";

    /**
     * Proves the token holds {@code scope}; {@code McpScopeEnforcement} calls this before any tool method runs.
     *
     * @throws cc.fascinated.monitor.common.exception.impl.ForbiddenException naming the missing scope
     */
    public void requireScope(McpTransportContext context, ApiTokenScope scope) {
        requirePrincipal(context).require(scope);
    }

    /** The user a tool acts as; the tool's scope was already enforced before the method ran. */
    public UserRow user(McpTransportContext context) {
        return requirePrincipal(context).user();
    }

    private ApiTokenPrincipal requirePrincipal(McpTransportContext context) {
        return principal(context).orElseThrow(() -> new UnauthorizedException("Missing API token"));
    }

    /** The caller's token, or empty when the transport carried no principal. */
    public Optional<ApiTokenPrincipal> principal(McpTransportContext context) {
        if (context != null && context.get(PRINCIPAL_KEY) instanceof ApiTokenPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }
}
