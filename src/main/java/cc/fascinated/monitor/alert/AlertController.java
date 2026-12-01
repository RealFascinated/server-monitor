package cc.fascinated.monitor.alert;

import cc.fascinated.monitor.alert.destination.AlertDestinationRequest;
import cc.fascinated.monitor.alert.destination.AlertDestinationResponse;
import cc.fascinated.monitor.alert.destination.AlertDestinationService;
import cc.fascinated.monitor.alert.destination.AlertDestinationUpdateRequest;
import cc.fascinated.monitor.alert.event.AlertEventResponse;
import cc.fascinated.monitor.alert.event.AlertEventState;
import cc.fascinated.monitor.alert.engine.AlertSilenceService;
import cc.fascinated.monitor.alert.event.AlertHistoryService;
import cc.fascinated.monitor.alert.group.AlertGroupRequest;
import cc.fascinated.monitor.alert.group.AlertGroupResponse;
import cc.fascinated.monitor.alert.group.AlertGroupService;
import cc.fascinated.monitor.alert.group.AlertGroupUpdateRequest;
import cc.fascinated.monitor.alert.preview.AlertMetricResponse;
import cc.fascinated.monitor.alert.preview.AlertPreviewRequest;
import cc.fascinated.monitor.alert.preview.AlertPreviewResponse;
import cc.fascinated.monitor.alert.preview.AlertPreviewService;
import cc.fascinated.monitor.alert.preview.AlertSeriesResponse;
import cc.fascinated.monitor.alert.preview.AlertSeriesService;
import cc.fascinated.monitor.alert.rule.AlertEnabledRequest;
import cc.fascinated.monitor.alert.rule.AlertRuleFilter;
import cc.fascinated.monitor.alert.rule.AlertRuleRequest;
import cc.fascinated.monitor.alert.rule.AlertRuleResponse;
import cc.fascinated.monitor.alert.rule.AlertRuleService;
import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.common.web.Pagination;
import cc.fascinated.monitor.user.UserRow;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Alerting endpoints: notification destinations, rule groups, rules, event history, the metric list and the chart series behind a rule.
 */
@RestController
@RequestMapping(value = "/v1/alerts")
public class AlertController {
    private final AlertRuleService ruleService;
    private final AlertGroupService groupService;
    private final AlertDestinationService destinationService;
    private final AlertHistoryService historyService;
    private final AlertPreviewService previewService;
    private final AlertSeriesService seriesService;
    private final AlertSilenceService silenceService;

    public AlertController(AlertRuleService ruleService, AlertGroupService groupService,
                           AlertDestinationService destinationService,
                           AlertHistoryService historyService, AlertPreviewService previewService,
                           AlertSeriesService seriesService, AlertSilenceService silenceService) {
        this.ruleService = ruleService;
        this.groupService = groupService;
        this.destinationService = destinationService;
        this.historyService = historyService;
        this.previewService = previewService;
        this.seriesService = seriesService;
        this.silenceService = silenceService;
    }

    /** The user's notification destinations. */
    @GetMapping("/destinations")
    public List<AlertDestinationResponse> listDestinations(@AuthenticatedUser UserRow user) {
        return this.destinationService.list(user);
    }

    /** Adds a notification destination. */
    @PostMapping("/destinations")
    public AlertDestinationResponse createDestination(@AuthenticatedUser UserRow user,
                                                      @Valid @RequestBody AlertDestinationRequest request) {
        return this.destinationService.create(user, request);
    }

    /** Updates a destination's name, target or settings. */
    @PatchMapping("/destinations/{id}")
    public AlertDestinationResponse updateDestination(@AuthenticatedUser UserRow user, @PathVariable long id,
                                                      @Valid @RequestBody AlertDestinationUpdateRequest request) {
        return this.destinationService.update(user, id, request);
    }

    /** Deletes a destination, refusing while rules still use it unless forced. */
    @DeleteMapping("/destinations/{id}")
    public void deleteDestination(@AuthenticatedUser UserRow user, @PathVariable long id,
                                  @RequestParam(defaultValue = "false") boolean force) {
        this.destinationService.delete(user, id, force);
    }

    /** Sends a test notification to a destination. */
    @PostMapping("/destinations/{id}/test")
    public void testDestination(@AuthenticatedUser UserRow user, @PathVariable long id) {
        this.destinationService.test(user, id);
    }

    /** The user's rule groups. */
    @GetMapping("/groups")
    public List<AlertGroupResponse> listGroups(@AuthenticatedUser UserRow user) {
        return this.groupService.list(user, null);
    }

    /** One of the user's rule groups. */
    @GetMapping("/groups/{id}")
    public AlertGroupResponse getGroup(@AuthenticatedUser UserRow user, @PathVariable long id) {
        return this.groupService.get(user, id);
    }

    /** Creates a rule group. */
    @PostMapping("/groups")
    public AlertGroupResponse createGroup(@AuthenticatedUser UserRow user, @Valid @RequestBody AlertGroupRequest request) {
        return this.groupService.create(user, request);
    }

    /** Updates a rule group's name, servers or destinations. */
    @PatchMapping("/groups/{id}")
    public AlertGroupResponse updateGroup(@AuthenticatedUser UserRow user, @PathVariable long id,
                                          @Valid @RequestBody AlertGroupUpdateRequest request) {
        return this.groupService.update(user, id, request);
    }

    /** Deletes a rule group and the rules inside it. */
    @DeleteMapping("/groups/{id}")
    public void deleteGroup(@AuthenticatedUser UserRow user, @PathVariable long id) {
        this.groupService.delete(user, id);
    }

    /** The user's rules, optionally only those in one group. */
    @GetMapping("/rules")
    public List<AlertRuleResponse> listRules(@AuthenticatedUser UserRow user,
                                             @RequestParam(required = false) Long groupId) {
        return this.ruleService.list(user, new AlertRuleFilter(groupId, null));
    }

    /** One of the user's rules. */
    @GetMapping("/rules/{id}")
    public AlertRuleResponse getRule(@AuthenticatedUser UserRow user, @PathVariable long id) {
        return this.ruleService.get(user, id);
    }

    /** Creates a rule. */
    @PostMapping("/rules")
    public AlertRuleResponse createRule(@AuthenticatedUser UserRow user, @RequestBody AlertRuleRequest request) {
        return this.ruleService.create(user, request);
    }

    /** Updates a rule. */
    @PatchMapping("/rules/{id}")
    public AlertRuleResponse updateRule(@AuthenticatedUser UserRow user, @PathVariable long id,
                                        @RequestBody AlertRuleRequest request) {
        return this.ruleService.update(user, id, request);
    }

    /** Enables or disables a rule. */
    @PostMapping("/rules/{id}/enabled")
    public AlertRuleResponse setRuleEnabled(@AuthenticatedUser UserRow user, @PathVariable long id,
                                            @RequestBody AlertEnabledRequest request) {
        return this.ruleService.setEnabled(user, id, request.enabled());
    }

    /** Deletes a rule and closes the alerts it has open. */
    @DeleteMapping("/rules/{id}")
    public void deleteRule(@AuthenticatedUser UserRow user, @PathVariable long id) {
        this.ruleService.delete(user, id);
    }

    /** One page of alert events, filterable by rule, group, server and state. */
    @GetMapping("/events")
    public Pagination.Page<AlertEventResponse> listEvents(
            @AuthenticatedUser UserRow user,
            @RequestParam int page,
            @RequestParam int count,
            @RequestParam(required = false) Long ruleId,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) Long serverId,
            @RequestParam(required = false) String state
    ) {
        return this.historyService.list(user, page, count, ruleId, groupId, serverId, AlertEventState.parse(state));
    }

    /** Mutes one firing alert until it recovers. */
    @PostMapping("/events/{id}/silence")
    public void silenceEvent(@AuthenticatedUser UserRow user, @PathVariable long id) {
        this.silenceService.setSilenced(user, id, true);
    }

    /** Unmutes a silenced alert. */
    @DeleteMapping("/events/{id}/silence")
    public void unsilenceEvent(@AuthenticatedUser UserRow user, @PathVariable long id) {
        this.silenceService.setSilenced(user, id, false);
    }

    /** How many alerts are firing for the user, for the UI badge. */
    @GetMapping("/firing-count")
    public long firingCount(@AuthenticatedUser UserRow user) {
        return this.historyService.firingCount(user);
    }

    /** Metrics a rule can be created on. */
    @GetMapping("/metrics")
    public List<AlertMetricResponse> listMetrics(@AuthenticatedUser UserRow user) {
        return this.seriesService.metrics();
    }

    /** Recent values of one metric on one server, for the rule editor's chart. */
    @GetMapping("/series")
    public AlertSeriesResponse listSeries(@AuthenticatedUser UserRow user, @RequestParam long serverId,
                                          @RequestParam String metric) {
        return this.seriesService.series(user, serverId, metric);
    }

    /** Evaluates a draft rule against current data without saving it. */
    @PostMapping("/preview")
    public AlertPreviewResponse preview(@AuthenticatedUser UserRow user, @RequestBody AlertPreviewRequest request) {
        return this.previewService.preview(user, request);
    }
}
