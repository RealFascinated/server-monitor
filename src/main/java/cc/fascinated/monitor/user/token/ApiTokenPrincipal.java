package cc.fascinated.monitor.user.token;

import cc.fascinated.monitor.common.exception.impl.ForbiddenException;
import cc.fascinated.monitor.user.UserRow;

import java.util.Set;

/** An authenticated API token: the user it acts as and what it is allowed to do. */
public record ApiTokenPrincipal(UserRow user, Set<ApiTokenScope> scopes) {

    /** True when the token was granted the scope. */
    public boolean has(ApiTokenScope scope) {
        return scope.isGrantedBy(this.scopes);
    }

    /** @throws ForbiddenException naming the missing scope */
    public UserRow require(ApiTokenScope scope) {
        if (!has(scope)) {
            throw new ForbiddenException(("This API token is missing the \"%s\" scope. Ask the user to create a token "
                    + "that has it under Account settings, API tokens").formatted(scope.id()));
        }
        return this.user;
    }
}
