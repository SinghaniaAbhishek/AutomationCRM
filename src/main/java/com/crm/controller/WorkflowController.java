package com.crm.controller;

import com.crm.service.WorkflowExecutionEngine;
import com.crm.service.WorkflowService;
import com.crm.service.WorkflowService.WorkflowDto;
import com.crm.security.PermissionCheck;
import com.crm.util.AuthenticationUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workflows")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('Admin','Manager')")
@PermissionCheck("MANAGE_WORKFLOW")
public class WorkflowController {

    private final WorkflowService workflowService;
    private final WorkflowExecutionEngine workflowExecutionEngine;
    private final AuthenticationUtils authenticationUtils;

    public WorkflowController(WorkflowService workflowService,
                              WorkflowExecutionEngine workflowExecutionEngine,
                              AuthenticationUtils authenticationUtils) {
        this.workflowService = workflowService;
        this.workflowExecutionEngine = workflowExecutionEngine;
        this.authenticationUtils = authenticationUtils;
    }

    @GetMapping
    public ResponseEntity<?> list(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<WorkflowDto> workflows = workflowService.listByOrganization(orgId);
        return ResponseEntity.ok(workflows);
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody WorkflowDto dto,
                                    Authentication authentication,
                                    HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        WorkflowDto created = workflowService.create(orgId, memberId, dto);
        return ResponseEntity.ok(created);
    }

    @PostMapping("/{id}/toggle")
    public ResponseEntity<?> toggle(@PathVariable("id") Long id,
                                    @RequestParam("enabled") boolean enabled,
                                    Authentication authentication,
                                    HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        WorkflowDto updated = workflowService.toggleEnabled(orgId, id, enabled);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/test")
    public ResponseEntity<?> test(@PathVariable("id") Long id,
                                  @RequestBody Map<String, Object> payload,
                                  Authentication authentication,
                                  HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);

        // Synthetic context: no specific event/entity, just arbitrary payload data
        WorkflowExecutionEngine.WorkflowEventContext ctx =
                new WorkflowExecutionEngine.WorkflowEventContext(
                        orgId,
                        memberId,
                        null,
                        null,
                        null,
                        payload
                );

        workflowExecutionEngine.executeSingleWorkflow(orgId, id, ctx);
        return ResponseEntity.ok("Test workflow execution triggered");
    }
}
