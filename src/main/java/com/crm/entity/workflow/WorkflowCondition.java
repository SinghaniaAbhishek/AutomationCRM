package com.crm.entity.workflow;

import jakarta.persistence.*;

@Entity
@Table(name = "workflow_conditions")
public class WorkflowCondition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "condition_id")
    private Long conditionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    private Workflow workflow;

    @Column(name = "field_path", nullable = false, length = 150)
    private String fieldPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "operator", nullable = false, length = 40)
    private WorkflowEnums.WorkflowConditionOperator operator;

    @Column(name = "comparison_value", length = 500)
    private String comparisonValue;

    @Column(name = "order_index")
    private Integer orderIndex;

    public Long getConditionId() {
        return conditionId;
    }

    public void setConditionId(Long conditionId) {
        this.conditionId = conditionId;
    }

    public Workflow getWorkflow() {
        return workflow;
    }

    public void setWorkflow(Workflow workflow) {
        this.workflow = workflow;
    }

    public String getFieldPath() {
        return fieldPath;
    }

    public void setFieldPath(String fieldPath) {
        this.fieldPath = fieldPath;
    }

    public WorkflowEnums.WorkflowConditionOperator getOperator() {
        return operator;
    }

    public void setOperator(WorkflowEnums.WorkflowConditionOperator operator) {
        this.operator = operator;
    }

    public String getComparisonValue() {
        return comparisonValue;
    }

    public void setComparisonValue(String comparisonValue) {
        this.comparisonValue = comparisonValue;
    }

    public Integer getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(Integer orderIndex) {
        this.orderIndex = orderIndex;
    }
}