package cc.fascinated.monitor.user.token;

import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.user.UserRow;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Token management. Uses session auth only, so an API token can never mint or revoke tokens. */
@RestController
@RequestMapping(value = "/v1/user/api-tokens")
public class ApiTokenController {
    private final ApiTokenService apiTokenService;

    public ApiTokenController(ApiTokenService apiTokenService) {
        this.apiTokenService = apiTokenService;
    }

    /** The user's active API tokens. */
    @GetMapping
    public List<ApiTokenResponse> list(@AuthenticatedUser UserRow user) {
        return this.apiTokenService.list(user);
    }

    /** Scopes a token can be granted. */
    @GetMapping("/scopes")
    public List<ApiTokenScopeResponse> scopes(@AuthenticatedUser UserRow user) {
        return this.apiTokenService.scopes();
    }

    /** Creates an API token and returns its secret once. */
    @PostMapping
    public ApiTokenCreatedResponse create(@AuthenticatedUser UserRow user,
                                          @RequestBody ApiTokenCreateRequest request) {
        return this.apiTokenService.create(user, request);
    }

    /** Revokes one of the user's tokens. */
    @DeleteMapping("/{id}")
    public void revoke(@AuthenticatedUser UserRow user, @PathVariable long id) {
        this.apiTokenService.revoke(user, id);
    }
}
