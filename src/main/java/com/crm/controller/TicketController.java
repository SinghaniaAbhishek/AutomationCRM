package com.crm.controller;

import com.crm.dto.TicketDto;
import com.crm.entity.TicketCategory;
import com.crm.entity.TicketPriority;
import com.crm.entity.TicketStatus;
import com.crm.security.PermissionCheck;
import com.crm.service.TicketService;
import com.crm.util.AuthenticationUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('Admin','Manager','Sales Rep','User')")
public class TicketController {

    private final TicketService ticketService;
    private final AuthenticationUtils authenticationUtils;

    public TicketController(TicketService ticketService,
                            AuthenticationUtils authenticationUtils) {
        this.ticketService = ticketService;
        this.authenticationUtils = authenticationUtils;
    }

    @GetMapping
    public ResponseEntity<?> list(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<TicketDto> tickets = ticketService.listTickets(orgId);
        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable("id") Long id,
                                 Authentication authentication,
                                 HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        TicketDto dto = ticketService.getTicket(orgId, id);
        return ResponseEntity.ok(dto);
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody TicketDto dto,
                                    Authentication authentication,
                                    HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        TicketDto created = ticketService.createTicket(orgId, memberId, dto);
        return ResponseEntity.ok(created);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('Admin','Manager','Sales Rep')")
    @PermissionCheck("ASSIGN_TICKET")
    public ResponseEntity<?> assign(@PathVariable("id") Long id,
                                    @RequestParam("assigneeId") Long assigneeId,
                                    Authentication authentication,
                                    HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        TicketDto updated = ticketService.assignTicket(orgId, id, assigneeId);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('Admin','Manager','Sales Rep')")
    public ResponseEntity<?> updateStatus(@PathVariable("id") Long id,
                                          @RequestParam("status") String statusName,
                                          Authentication authentication,
                                          HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        TicketDto updated = ticketService.updateStatus(orgId, id, statusName);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<?> addComment(@PathVariable("id") Long id,
                                        @RequestBody TicketDto.TicketCommentDto dto,
                                        Authentication authentication,
                                        HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        TicketDto.TicketCommentDto created = ticketService.addComment(orgId, id, memberId, dto);
        return ResponseEntity.ok(created);
    }

    @GetMapping("/my")
    public ResponseEntity<?> myTickets(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        return ResponseEntity.ok(ticketService.listTicketsForAssignee(orgId, memberId));
    }

    @GetMapping("/priorities")
    public ResponseEntity<?> priorities(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<TicketPriority> list = ticketService.listPriorities(orgId);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/statuses")
    public ResponseEntity<?> statuses(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<TicketStatus> list = ticketService.listStatuses(orgId);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/categories")
    public ResponseEntity<?> categories(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<TicketCategory> list = ticketService.listCategories(orgId);
        return ResponseEntity.ok(list);
    }
}