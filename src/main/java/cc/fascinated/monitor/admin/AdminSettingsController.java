package cc.fascinated.monitor.admin;

import cc.fascinated.monitor.auth.AuthenticatedAdmin;
import cc.fascinated.monitor.settings.SettingResponse;
import cc.fascinated.monitor.settings.SettingsService;
import cc.fascinated.monitor.settings.UpdateSettingRequest;
import cc.fascinated.monitor.user.UserRow;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin settings endpoints: reading and changing the global settings. */
@RestController
@RequestMapping(value = "/v1/admin/settings")
public class AdminSettingsController {
    private final SettingsService settingsService;

    public AdminSettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    /** Every setting with its current value. */
    @GetMapping
    public List<SettingResponse> getSettings(@AuthenticatedAdmin UserRow admin) {
        return this.settingsService.getSettings();
    }

    /** Validates and stores one setting's value. */
    @PutMapping(value = "/{key}")
    public SettingResponse updateSetting(
            @AuthenticatedAdmin UserRow admin,
            @PathVariable String key,
            @Valid @RequestBody UpdateSettingRequest request
    ) {
        return this.settingsService.updateSetting(key, request.value());
    }
}
