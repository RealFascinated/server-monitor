package cc.fascinated.monitor.user.preference;

import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.user.UserRow;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints for the signed-in user's UI preferences. */
@RestController
@RequestMapping("/v1/user/preferences")
public class UserPreferencesController {
    private final UserPreferencesService userPreferencesService;

    public UserPreferencesController(UserPreferencesService userPreferencesService) {
        this.userPreferencesService = userPreferencesService;
    }

    /** Every preference with its effective value. */
    @GetMapping
    public List<UserPreferenceResponse> getPreferences(@AuthenticatedUser UserRow user) {
        return this.userPreferencesService.getPreferences(user.getId());
    }

    /** Validates and stores one preference. */
    @PutMapping("/{key}")
    public UserPreferenceResponse updatePreference(
            @AuthenticatedUser UserRow user,
            @PathVariable String key,
            @Valid @RequestBody UpdateUserPreferenceRequest request
    ) {
        return this.userPreferencesService.updatePreference(user.getId(), key, request.value());
    }
}
