package com.crm.repository;

import com.crm.entity.Organization;
import com.crm.entity.workflow.Workflow;
import com.crm.entity.workflow.WorkflowEnums.WorkflowEventType;
import com.crm.entity.workflow.WorkflowEnums.WorkflowTriggerType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, Long> {

    List<Workflow> findByOrganizationAndTriggerTypeAndEnabledIsTrueAndEventType(
            Organization organization,
            WorkflowTriggerType triggerType,
            WorkflowEventType eventType
    );

    List<Workflow> findByOrganizationAndTriggerTypeAndEnabledIsTrue(
            Organization organization,
            WorkflowTriggerType triggerType
    );

    List<Workflow> findByOrganizationOrderByCreatedAtDesc(Organization organization);
}