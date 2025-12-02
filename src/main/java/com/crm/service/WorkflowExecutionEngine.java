package com.crm.service;

import com.crm.entity.Activity;
import com.crm.entity.Deal;
import com.crm.entity.Lead;
import com.crm.entity.Member;
import com.crm.entity.Organization;
import com.crm.entity.Ticket;
import com.crm.entity.workflow.Workflow;
import com.crm.entity.workflow.WorkflowAction;
import com.crm.entity.workflow.WorkflowCondition;
import com.crm.entity.workflow.WorkflowEnums;
import com.crm.entity.workflow.WorkflowEnums.WorkflowActionType;
import com.crm.entity.workflow.WorkflowEnums.WorkflowConditionOperator;
import com.crm.entity.workflow.WorkflowEnums.WorkflowExecutionStatus;
import com.crm.entity.workflow.WorkflowEnums.WorkflowEventType;
import com.crm.entity.workflow.WorkflowEnums.WorkflowTriggerType;
import com.crm.entity.workflow.WorkflowExecutionLog;
import com.crm.repository.ActivityRepository;
import com.crm.repository.DealRepository;
import com.crm.repository.LeadRepository;
import com.crm.repository.MemberRepository;
import com.crm.repository.OrganizationRepository;
import com.crm.repository.TicketRepository;
import com.crm.repository.WorkflowActionRepository;
import com.crm.repository.WorkflowConditionRepository;
import com.crm.repository.WorkflowExecutionLogRepository;
import com.crm.repository.WorkflowRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.scheduling.annotation.Async;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class WorkflowExecutionEngine {

    private static final Logger log = LoggerFactory.getLogger(WorkflowExecutionEngine.class);

    private final WorkflowRepository workflowRepository;
    private final WorkflowConditionRepository conditionRepository;
    private final WorkflowActionRepository actionRepository;
    private final WorkflowExecutionLogRepository logRepository;
    private final OrganizationRepository organizationRepository;
    private final MemberRepository memberRepository;
    private final ActivityRepository activityRepository;
    private final LeadRepository leadRepository;
    private final DealRepository dealRepository;
    private final TicketRepository ticketRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;
    private final RestTemplate restTemplate = new RestTemplate();

    public WorkflowExecutionEngine(WorkflowRepository workflowRepository,
                                   WorkflowConditionRepository conditionRepository,
                                   WorkflowActionRepository actionRepository,
                                   WorkflowExecutionLogRepository logRepository,
                                   OrganizationRepository organizationRepository,
                                   MemberRepository memberRepository,
                                   ActivityRepository activityRepository,
                                   LeadRepository leadRepository,
                                   DealRepository dealRepository,
                                   TicketRepository ticketRepository,
                                   EmailService emailService,
                                   NotificationService notificationService) {
        this.workflowRepository = workflowRepository;
        this.conditionRepository = conditionRepository;
        this.actionRepository = actionRepository;
        this.logRepository = logRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.activityRepository = activityRepository;
        this.leadRepository = leadRepository;
        this.dealRepository = dealRepository;
        this.ticketRepository = ticketRepository;
        this.emailService = emailService;
        this.notificationService = notificationService;
    }

    public static class WorkflowEventContext {
        private final Long orgId;
        private final Long actorMemberId;
        private final WorkflowEventType eventType;
        private final String entityType;
        private final Long entityId;
        private final Map<String, Object> data;

        public WorkflowEventContext(Long orgId,
                                    Long actorMemberId,
                                    WorkflowEventType eventType,
                                    String entityType,
                                    Long entityId,
                                    Map<String, Object> data) {
            this.orgId = orgId;
            this.actorMemberId = actorMemberId;
            this.eventType = eventType;
            this.entityType = entityType;
            this.entityId = entityId;
            this.data = data;
        }

        public Long getOrgId() {
            return orgId;
        }

        public Long getActorMemberId() {
            return actorMemberId;
        }

        public WorkflowEventType getEventType() {
            return eventType;
        }

        public String getEntityType() {
            return entityType;
        }

        public Long getEntityId() {
            return entityId;
        }

        public Map<String, Object> getData() {
            return data;
        }
    }

    @Async
    @Transactional
    public void handleEvent(WorkflowEventContext ctx) {
        try {
            Organization org = organizationRepository.findById(ctx.getOrgId())
                    .orElseThrow(() -> new RuntimeException("Organization not found"));

            List<Workflow> workflows;
            if (ctx.getEventType() != null) {
                workflows = workflowRepository
                        .findByOrganizationAndTriggerTypeAndEnabledIsTrueAndEventType(
                                org, WorkflowTriggerType.EVENT, ctx.getEventType());
            } else {
                // Fallback: when eventType is null (e.g. from test endpoint), execute all enabled EVENT workflows
                workflows = workflowRepository
                        .findByOrganizationAndTriggerTypeAndEnabledIsTrue(org, WorkflowTriggerType.EVENT);
            }

            for (Workflow workflow : workflows) {
                executeWorkflow(workflow, org, ctx);
            }
        } catch (Exception e) {
            log.error("Error handling workflow event {} for org {}: {}",
                    ctx.getEventType(), ctx.getOrgId(), e.getMessage(), e);
        }
    }

    /**
     * Execute a single workflow instance directly. Used by the test endpoint to
     * run a specific workflow against an arbitrary payload without requiring an
     * application event.
     */
    @Async
    @Transactional
    public void executeSingleWorkflow(Long orgId, Long workflowId, WorkflowEventContext ctx) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Workflow workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new RuntimeException("Workflow not found"));
        if (!workflow.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Workflow does not belong to this organization");
        }
        executeWorkflow(workflow, org, ctx);
    }

    @Async
    @Scheduled(cron = "0 */5 * * * *") // every 5 minutes
    @Transactional
    public void runScheduled() {
        List<Organization> orgs = organizationRepository.findAll();
        for (Organization org : orgs) {
            List<Workflow> workflows = workflowRepository
                    .findByOrganizationAndTriggerTypeAndEnabledIsTrue(org, WorkflowTriggerType.SCHEDULED);
            for (Workflow workflow : workflows) {
                WorkflowEventContext ctx = new WorkflowEventContext(
                        org.getOrgId(),
                        null,
                        null,
                        null,
                        null,
                        Map.of("now", OffsetDateTime.now().toString())
                );
                executeWorkflow(workflow, org, ctx);
            }
        }
    }

    private void executeWorkflow(Workflow workflow, Organization org, WorkflowEventContext ctx) {
        WorkflowExecutionLog logEntry = new WorkflowExecutionLog();
        logEntry.setWorkflow(workflow);
        logEntry.setOrganization(org);
        logEntry.setStatus(WorkflowExecutionStatus.SUCCESS);
        logEntry.setEventType(ctx.getEventType() != null ? ctx.getEventType().name() : null);
        logEntry.setEntityType(ctx.getEntityType());
        logEntry.setEntityId(ctx.getEntityId());
        logEntry.setStartedAt(OffsetDateTime.now());

        try {
            List<WorkflowCondition> conditions = conditionRepository.findByWorkflowOrderByOrderIndexAsc(workflow);
            Map<String, Object> data = ctx.getData();

            boolean allMatch = conditions.stream().allMatch(c -> evaluateCondition(c, data));
            if (!allMatch) {
                log.debug("Workflow {} conditions did not match; skipping.", workflow.getWorkflowId());
                logEntry.setFinishedAt(OffsetDateTime.now());
                logRepository.save(logEntry);
                return;
            }

            List<WorkflowAction> actions = actionRepository.findByWorkflowOrderByOrderIndexAsc(workflow);
            actions.stream()
                    .sorted(Comparator.comparing(a -> a.getOrderIndex() == null ? 0 : a.getOrderIndex()))
                    .forEach(a -> performAction(a, org, ctx));

            // Auto-log an activity for workflow execution for traceability
            try {
                Member actor = null;
                if (ctx.getActorMemberId() != null) {
                    actor = memberRepository.findById(ctx.getActorMemberId()).orElse(null);
                }
                if (actor != null) {
                    Activity activity = new Activity();
                    activity.setActivityType("System");
                    activity.setSubject("Workflow executed: " + workflow.getName());
                    activity.setDescription("Workflow '" + workflow.getName() + "' executed for entity "
                            + ctx.getEntityType() + "#" + ctx.getEntityId());
                    activity.setOrganization(org);
                    activity.setMember(actor);
                    activityRepository.save(activity);
                }
            } catch (Exception activityEx) {
                log.warn("Failed to log workflow execution activity: {}", activityEx.getMessage());
            }

            logEntry.setFinishedAt(OffsetDateTime.now());
            logRepository.save(logEntry);
        } catch (Exception ex) {
            log.error("Workflow {} execution failed: {}", workflow.getWorkflowId(), ex.getMessage(), ex);
            logEntry.setStatus(WorkflowExecutionStatus.FAILED);
            logEntry.setErrorMessage(ex.getMessage());
            logEntry.setFinishedAt(OffsetDateTime.now());
            logRepository.save(logEntry);
        }
    }

    private boolean evaluateCondition(WorkflowCondition condition, Map<String, Object> data) {
        if (data == null) {
            return false;
        }

        Object value = data.get(condition.getFieldPath());
        String comparison = condition.getComparisonValue();
        WorkflowConditionOperator op = condition.getOperator();

        if (op == WorkflowConditionOperator.IS_TRUE) {
            return value instanceof Boolean && (Boolean) value;
        }
        if (op == WorkflowConditionOperator.IS_FALSE) {
            return value instanceof Boolean && !(Boolean) value;
        }
        if (value == null) {
            return false;
        }

        String actual = String.valueOf(value);

        switch (op) {
            case EQUALS:
                return actual.equals(comparison);
            case NOT_EQUALS:
                return !actual.equals(comparison);
            case CONTAINS:
                return actual.contains(comparison);
            case GREATER_THAN:
                return compareNumbers(actual, comparison) > 0;
            case LESS_THAN:
                return compareNumbers(actual, comparison) < 0;
            case GREATER_OR_EQUAL:
                return compareNumbers(actual, comparison) >= 0;
            case LESS_OR_EQUAL:
                return compareNumbers(actual, comparison) <= 0;
            default:
                return false;
        }
    }

    private int compareNumbers(String a, String b) {
        try {
            double da = Double.parseDouble(a);
            double db = Double.parseDouble(b);
            return Double.compare(da, db);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void performAction(WorkflowAction action, Organization org, WorkflowEventContext ctx) {
        WorkflowActionType type = action.getActionType();
        String config = action.getConfigJson();
        Map<String, Object> data = ctx.getData();

        try {
            switch (type) {
                case CREATE_TASK:
                case LOG_ACTIVITY:
                    createActivityFromConfig(type, org, ctx, config, data);
                    break;
                case SEND_EMAIL:
                    sendEmailFromConfig(org, ctx, config, data);
                    break;
                case TRIGGER_WEBHOOK:
                    triggerWebhook(config, data);
                    break;
                case UPDATE_LEAD_FIELD:
                    updateLeadFieldFromConfig(org, ctx, config, data);
                    break;
                case ASSIGN_MEMBER:
                    assignMemberFromConfig(org, ctx, config, data);
                    break;
                case CHANGE_DEAL_STAGE:
                    changeDealStageFromConfig(org, ctx, config, data);
                    break;
                default:
                    log.warn("Unknown workflow action type: {}", type);
            }
        } catch (Exception ex) {
            log.error("Error performing workflow action {}: {}", type, ex.getMessage(), ex);
            throw new RuntimeException("Action " + type + " failed: " + ex.getMessage(), ex);
        }
    }

    private Long parseLongOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String getConfigValue(String configJson, String key) {
        if (configJson == null || configJson.isBlank() || key == null) {
            return null;
        }
        String result = null;
        String[] pairs = configJson.split(";");
        for (String p : pairs) {
            String[] kv = p.split(":", 2);
            if (kv.length == 2 && key.equalsIgnoreCase(kv[0].trim())) {
                result = kv[1].trim();
                break;
            }
        }
        return result;
    }

    private void updateLeadFieldFromConfig(Organization org,
                                           WorkflowEventContext ctx,
                                           String configJson,
                                           Map<String, Object> data) {
        if (ctx.getEntityId() == null && (data == null || !data.containsKey("leadId"))) {
            log.debug("UPDATE_LEAD_FIELD skipped: no lead context available");
            return;
        }
        Long leadId = ctx.getEntityId();
        if (leadId == null && data != null) {
            Object v = data.get("leadId");
            if (v instanceof Number) {
                leadId = ((Number) v).longValue();
            } else if (v instanceof String) {
                leadId = parseLongOrNull((String) v);
            }
        }
        if (leadId == null) {
            log.debug("UPDATE_LEAD_FIELD skipped: unable to resolve leadId");
            return;
        }

        String field = getConfigValue(configJson, "field");
        String value = getConfigValue(configJson, "value");
        if (field == null) {
            log.warn("UPDATE_LEAD_FIELD missing 'field' in config; skipping");
            return;
        }

        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new RuntimeException("Lead not found for workflow action"));
        if (!lead.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Lead does not belong to workflow organization");
        }

        switch (field) {
            case "isVerified":
                lead.setIsVerified("true".equalsIgnoreCase(value) || "1".equals(value));
                break;
            case "source":
                lead.setSource(value);
                break;
            case "companySize":
                try {
                    lead.setCompanySize(value != null ? Integer.parseInt(value) : null);
                } catch (NumberFormatException ignored) {}
                break;
            case "qualityLabel":
                lead.setQualityLabel(value);
                break;
            case "score":
                try {
                    lead.setScore(value != null ? Integer.parseInt(value) : null);
                } catch (NumberFormatException ignored) {}
                break;
            default:
                log.warn("UPDATE_LEAD_FIELD: unsupported field '{}'", field);
                return;
        }

        leadRepository.save(lead);
    }

    private void assignMemberFromConfig(Organization org,
                                        WorkflowEventContext ctx,
                                        String configJson,
                                        Map<String, Object> data) {
        String memberIdStr = getConfigValue(configJson, "memberId");
        Long targetMemberId = parseLongOrNull(memberIdStr);
        if (targetMemberId == null) {
            // fallback to actor as assignee
            targetMemberId = ctx.getActorMemberId();
        }
        if (targetMemberId == null) {
            log.debug("ASSIGN_MEMBER skipped: no member id available");
            return;
        }

        Member target = memberRepository.findById(targetMemberId)
                .orElseThrow(() -> new RuntimeException("Member not found for ASSIGN_MEMBER"));
        if (!target.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Target member does not belong to workflow organization");
        }

        String entityType = ctx.getEntityType();
        Long entityId = ctx.getEntityId();
        if (entityType == null || entityId == null) {
            log.debug("ASSIGN_MEMBER skipped: missing entity context");
            return;
        }

        switch (entityType) {
            case "LEAD":
                leadRepository.findById(entityId).ifPresent(lead -> {
                    if (lead.getOrganization().getOrgId().equals(org.getOrgId())) {
                        lead.setMember(target);
                        leadRepository.save(lead);
                    }
                });
                break;
            case "DEAL":
                dealRepository.findById(entityId).ifPresent(deal -> {
                    if (deal.getOrganization().getOrgId().equals(org.getOrgId())) {
                        deal.setMember(target);
                        dealRepository.save(deal);
                    }
                });
                break;
            case "TICKET":
                ticketRepository.findById(entityId).ifPresent(ticket -> {
                    if (ticket.getOrganization().getOrgId().equals(org.getOrgId())) {
                        ticket.setAssignee(target);
                        ticketRepository.save(ticket);
                    }
                });
                break;
            default:
                log.warn("ASSIGN_MEMBER: unsupported entity type '{}'", entityType);
        }
    }

    private void changeDealStageFromConfig(Organization org,
                                           WorkflowEventContext ctx,
                                           String configJson,
                                           Map<String, Object> data) {
        if (!"DEAL".equals(ctx.getEntityType()) || ctx.getEntityId() == null) {
            log.debug("CHANGE_DEAL_STAGE skipped: workflow not bound to a DEAL entity");
            return;
        }
        String stage = getConfigValue(configJson, "stage");
        if (stage == null || stage.isBlank()) {
            log.warn("CHANGE_DEAL_STAGE missing 'stage' in config; skipping");
            return;
        }

        Deal deal = dealRepository.findById(ctx.getEntityId())
                .orElseThrow(() -> new RuntimeException("Deal not found for CHANGE_DEAL_STAGE"));
        if (!deal.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Deal does not belong to workflow organization");
        }

        String oldStage = deal.getDealStage();
        if (stage.equals(oldStage)) {
            return; // nothing to do
        }
        deal.setDealStage(stage);
        dealRepository.save(deal);

        // Log an activity for the stage change so that analytics and timelines capture it
        try {
            Member owner = deal.getMember();
            if (owner != null) {
                Activity activity = new Activity();
                activity.setActivityType("System");
                activity.setSubject("Deal stage changed (workflow)");
                activity.setDescription("Deal '" + deal.getDealName() + "' moved from "
                        + oldStage + " to " + stage + " via workflow.");
                activity.setOrganization(org);
                activity.setMember(owner);
                activity.setDeal(deal);
                activityRepository.save(activity);
            }
        } catch (Exception ex) {
            log.warn("Failed to log activity for CHANGE_DEAL_STAGE: {}", ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void createActivityFromConfig(WorkflowActionType type,
                                          Organization org,
                                          WorkflowEventContext ctx,
                                          String configJson,
                                          Map<String, Object> data) {
        // Very simple config parsing using a tiny subset of JSON via Map.of pattern:
        // Expecting keys: subject, description, activityType, assigneeMemberId
        String subject = "Automated task";
        String description = "Generated by workflow";
        String activityType = type == WorkflowActionType.CREATE_TASK ? "Task" : "Log";
        Long assigneeId = ctx.getActorMemberId();

        try {
            if (configJson != null && !configJson.isBlank()) {
                // naive parsing: expecting 'key:value' pairs separated by ';'
                // e.g. "subject:New lead,description:Lead {{leadName}} created"
                String[] pairs = configJson.split(";");
                for (String p : pairs) {
                    String[] kv = p.split(":", 2);
                    if (kv.length == 2) {
                        String key = kv[0].trim();
                        String val = kv[1].trim();
                        if ("subject".equalsIgnoreCase(key)) subject = val;
                        else if ("description".equalsIgnoreCase(key)) description = val;
                        else if ("activityType".equalsIgnoreCase(key)) activityType = val;
                        else if ("assigneeMemberId".equalsIgnoreCase(key)) {
                            try { assigneeId = Long.parseLong(val); } catch (NumberFormatException ignored) {}
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse workflow activity config; using defaults: {}", e.getMessage());
        }

        Member member = null;
        if (assigneeId != null) {
            member = memberRepository.findById(assigneeId).orElse(null);
        }
        if (member == null && ctx.getActorMemberId() != null) {
            member = memberRepository.findById(ctx.getActorMemberId()).orElse(null);
        }

        Activity activity = new Activity();
        activity.setActivityType(activityType);
        activity.setSubject(subject);
        activity.setDescription(description);
        activity.setOrganization(org);
        if (member != null) {
            activity.setMember(member);
        }
        activityRepository.save(activity);
    }

    private void sendEmailFromConfig(Organization org,
                                     WorkflowEventContext ctx,
                                     String configJson,
                                     Map<String, Object> data) {
        // We already have a generic EmailService for support; here we'll just send a simple notification
        // to the organization email or actor email. Full templating can be added later.
        String subject = "Workflow notification";
        String message = "A workflow has been triggered.";

        try {
            if (configJson != null && !configJson.isBlank()) {
                String[] pairs = configJson.split(";");
                for (String p : pairs) {
                    String[] kv = p.split(":", 2);
                    if (kv.length == 2) {
                        String key = kv[0].trim();
                        String val = kv[1].trim();
                        if ("subject".equalsIgnoreCase(key)) subject = val;
                        else if ("message".equalsIgnoreCase(key)) message = val;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse workflow email config; using defaults: {}", e.getMessage());
        }

        // Use notification service to create in-app notification and EmailService for email
        Long recipientId = ctx.getActorMemberId();
        if (recipientId != null) {
            notificationService.notify(org.getOrgId(), recipientId,
                    "WORKFLOW_EXECUTED", subject, message, null);
        }

        // Optionally send an email to org email as a summary
        try {
            // Reuse support email channel in a generic way
            com.crm.dto.SupportRequestDto dto = new com.crm.dto.SupportRequestDto();
            dto.setSubject(subject);
            dto.setMessage(message + "\n\nOrg: " + org.getOrgName());
            emailService.sendSupportRequest(dto, null, org);
        } catch (Exception e) {
            log.warn("Failed to send workflow email: {}", e.getMessage());
        }
    }

    private void triggerWebhook(String configJson, Map<String, Object> data) {
        if (configJson == null || configJson.isBlank()) {
            return;
        }
        String url = null;
        try {
            String[] pairs = configJson.split(";");
            for (String p : pairs) {
                String[] kv = p.split(":", 2);
                if (kv.length == 2 && "url".equalsIgnoreCase(kv[0].trim())) {
                    url = kv[1].trim();
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse webhook config: {}", e.getMessage());
        }
        if (url == null || url.isBlank()) {
            return;
        }

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, data, String.class);
            log.info("Webhook called {} with status {}", url, response.getStatusCode());
        } catch (Exception e) {
            log.warn("Failed to call webhook {}: {}", url, e.getMessage());
        }
    }
}