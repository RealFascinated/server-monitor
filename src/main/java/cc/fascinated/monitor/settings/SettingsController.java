package cc.fascinated.monitor.settings;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Public settings endpoint: the values any client may read. */
@RestController
@RequestMapping(value = "/v1/settings")
public class SettingsController {
    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    /** Settings marked safe to expose to clients. */
    @GetMapping
    public List<SettingResponse> getPublicSettings() {
        return this.settingsService.getPublicSettings();
    }
}
