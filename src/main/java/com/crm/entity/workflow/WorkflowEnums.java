package com.crm.entity.workflow;

public class WorkflowEnums {

    public enum WorkflowTriggerType {
        EVENT,
        SCHEDULED
    }

    public enum WorkflowEventType {
        LEAD_CREATED,
        LEAD_UPDATED,
        DEAL_STAGE_CHANGED,
        ACTIVITY_LOGGED,
        TICKET_CREATED,
        CONTACT_UPDATED
    }

    public enum WorkflowConditionOperator {
        EQUALS,
        NOT_EQUALS,
        GREATER_THAN,
        LESS_THAN,
        GREATER_OR_EQUAL,
        LESS_OR_EQUAL,
        CONTAINS,
        IS_TRUE,
        IS_FALSE
    }

    public enum WorkflowActionType {
        CREATE_TASK,
        SEND_EMAIL,
        UPDATE_LEAD_FIELD,
        ASSIGN_MEMBER,
        CHANGE_DEAL_STAGE,
        LOG_ACTIVITY,
        TRIGGER_WEBHOOK
    }

    public enum WorkflowExecutionStatus {
        SUCCESS,
        FAILED
    }
}