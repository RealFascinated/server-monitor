package cc.fascinated.monitor.agent;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints the installed agent polls for its own version and updates. */
@RestController
@RequestMapping(value = "/v1/agent")
public class AgentController {
    private final AgentUpdateService agentUpdateService;

    public AgentController(AgentUpdateService agentUpdateService) {
        this.agentUpdateService = agentUpdateService;
    }

    /** The newest published agent version. */
    @GetMapping(value = "/latest")
    public AgentLatestVersionResponse getLatestVersion() {
        return new AgentLatestVersionResponse(this.agentUpdateService.getLatestVersion());
    }

    /** An update to the newest agent release when it is newer than the given version, otherwise no content. */
    @GetMapping(value = "/update")
    public ResponseEntity<AgentUpdateResponse> checkUpdate(@RequestParam String version) {
        return this.agentUpdateService.checkUpdate(version)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
