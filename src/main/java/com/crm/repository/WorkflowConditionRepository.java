package com.crm.repository;

import com.crm.entity.workflow.Workflow;
import com.crm.entity.workflow.WorkflowCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowConditionRepository extends JpaRepository<WorkflowCondition, Long> {

    List<WorkflowCondition> findByWorkflowOrderByOrderIndexAsc(Workflow workflow);
}