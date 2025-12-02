package com.crm.repository;

import com.crm.entity.workflow.Workflow;
import com.crm.entity.workflow.WorkflowAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowActionRepository extends JpaRepository<WorkflowAction, Long> {

    List<WorkflowAction> findByWorkflowOrderByOrderIndexAsc(Workflow workflow);
}