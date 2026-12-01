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
     * Every tool calls this first: it proves the token holds {@code scope} and returns the user to act as.
     *
     * @throws cc.fascinated.monitor.common.exception.impl.ForbiddenException naming the missing scope
     */
    public UserRow require(McpTransportContext context, ApiTokenScope scope) {
        return principal(context).orElseThrow(() -> new UnauthorizedException("Missing API token")).require(scope);
    }

    /** The caller's token, or empty when the transport carried no principal. */
    public Optional<ApiTokenPrincipal> principal(McpTransportContext context) {
        if (context != null && context.get(PRINCIPAL_KEY) instanceof ApiTokenPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }
}
