package com.crm.service;

import com.crm.entity.Member;
import com.crm.entity.Organization;
import com.crm.entity.workflow.Workflow;
import com.crm.entity.workflow.WorkflowAction;
import com.crm.entity.workflow.WorkflowCondition;
import com.crm.entity.workflow.WorkflowEnums;
import com.crm.entity.workflow.WorkflowEnums.WorkflowTriggerType;
import com.crm.repository.MemberRepository;
import com.crm.repository.OrganizationRepository;
import com.crm.repository.WorkflowActionRepository;
import com.crm.repository.WorkflowConditionRepository;
import com.crm.repository.WorkflowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final WorkflowConditionRepository conditionRepository;
    private final WorkflowActionRepository actionRepository;
    private final OrganizationRepository organizationRepository;
    private final MemberRepository memberRepository;

    public WorkflowService(WorkflowRepository workflowRepository,
                           WorkflowConditionRepository conditionRepository,
                           WorkflowActionRepository actionRepository,
                           OrganizationRepository organizationRepository,
                           MemberRepository memberRepository) {
        this.workflowRepository = workflowRepository;
        this.conditionRepository = conditionRepository;
        this.actionRepository = actionRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public List<WorkflowDto> listByOrganization(Long orgId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        return workflowRepository.findByOrganizationOrderByCreatedAtDesc(org).
                stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional
    public WorkflowDto create(Long orgId, Long memberId, WorkflowDto dto) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Workflow w = new Workflow();
        w.setOrganization(org);
        w.setCreatedBy(member);
        w.setName(dto.name);
        w.setDescription(dto.description);
        w.setTriggerType(dto.triggerType);
        w.setEventType(dto.eventType);
        w.setScheduleCron(dto.scheduleCron);
        w.setEnabled(dto.enabled != null ? dto.enabled : Boolean.TRUE);

        Workflow saved = workflowRepository.save(w);

        if (dto.conditions != null) {
            int idx = 0;
            for (WorkflowConditionDto cDto : dto.conditions) {
                WorkflowCondition c = new WorkflowCondition();
                c.setWorkflow(saved);
                c.setFieldPath(cDto.fieldPath);
                c.setOperator(cDto.operator);
                c.setComparisonValue(cDto.comparisonValue);
                c.setOrderIndex(idx++);
                conditionRepository.save(c);
            }
        }

        if (dto.actions != null) {
            int idx = 0;
            for (WorkflowActionDto aDto : dto.actions) {
                WorkflowAction a = new WorkflowAction();
                a.setWorkflow(saved);
                a.setActionType(aDto.actionType);
                a.setConfigJson(aDto.configJson);
                a.setOrderIndex(idx++);
                actionRepository.save(a);
            }
        }

        return toDto(saved);
    }

    @Transactional
    public WorkflowDto toggleEnabled(Long orgId, Long workflowId, boolean enabled) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Workflow w = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new RuntimeException("Workflow not found"));
        if (!w.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Workflow does not belong to this organization");
        }
        w.setEnabled(enabled);
        return toDto(w);
    }

    private WorkflowDto toDto(Workflow w) {
        WorkflowDto dto = new WorkflowDto();
        dto.workflowId = w.getWorkflowId();
        dto.name = w.getName();
        dto.description = w.getDescription();
        dto.triggerType = w.getTriggerType();
        dto.eventType = w.getEventType();
        dto.scheduleCron = w.getScheduleCron();
        dto.enabled = w.isEnabled();
        dto.orgId = w.getOrganization().getOrgId();
        dto.createdById = w.getCreatedBy().getMemberId();
        dto.createdByName = w.getCreatedBy().getName();
        dto.createdAt = w.getCreatedAt();
        dto.updatedAt = w.getUpdatedAt();
        dto.conditions = conditionRepository.findByWorkflowOrderByOrderIndexAsc(w)
                .stream().map(c -> {
                    WorkflowConditionDto cDto = new WorkflowConditionDto();
                    cDto.conditionId = c.getConditionId();
                    cDto.fieldPath = c.getFieldPath();
                    cDto.operator = c.getOperator();
                    cDto.comparisonValue = c.getComparisonValue();
                    return cDto;
                }).collect(Collectors.toList());
        dto.actions = actionRepository.findByWorkflowOrderByOrderIndexAsc(w)
                .stream().map(a -> {
                    WorkflowActionDto aDto = new WorkflowActionDto();
                    aDto.actionId = a.getActionId();
                    aDto.actionType = a.getActionType();
                    aDto.configJson = a.getConfigJson();
                    return aDto;
                }).collect(Collectors.toList());
        return dto;
    }

    // DTOs for controller / frontend use
    public static class WorkflowDto {
        public Long workflowId;
        public String name;
        public String description;
        public WorkflowTriggerType triggerType;
        public WorkflowEnums.WorkflowEventType eventType;
        public String scheduleCron;
        public Boolean enabled;
        public Long orgId;
        public Long createdById;
        public String createdByName;
        public java.time.OffsetDateTime createdAt;
        public java.time.OffsetDateTime updatedAt;
        public java.util.List<WorkflowConditionDto> conditions;
        public java.util.List<WorkflowActionDto> actions;
    }

    public static class WorkflowConditionDto {
        public Long conditionId;
        public String fieldPath;
        public WorkflowEnums.WorkflowConditionOperator operator;
        public String comparisonValue;
    }

    public static class WorkflowActionDto {
        public Long actionId;
        public WorkflowEnums.WorkflowActionType actionType;
        public String configJson;
    }
}