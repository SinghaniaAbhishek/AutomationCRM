package com.crm.service;

import com.crm.dto.TicketDto;
import com.crm.dto.TicketDto.TicketCommentDto;
import com.crm.entity.Member;
import com.crm.entity.Organization;
import com.crm.entity.Ticket;
import com.crm.entity.TicketCategory;
import com.crm.entity.TicketComment;
import com.crm.entity.TicketPriority;
import com.crm.entity.TicketStatus;
import com.crm.entity.workflow.WorkflowEnums.WorkflowEventType;
import com.crm.repository.MemberRepository;
import com.crm.repository.OrganizationRepository;
import com.crm.repository.TicketCategoryRepository;
import com.crm.repository.TicketCommentRepository;
import com.crm.repository.TicketPriorityRepository;
import com.crm.repository.TicketRepository;
import com.crm.repository.TicketStatusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketCategoryRepository categoryRepository;
    private final TicketPriorityRepository priorityRepository;
    private final TicketStatusRepository statusRepository;
    private final TicketCommentRepository commentRepository;
    private final OrganizationRepository organizationRepository;
    private final MemberRepository memberRepository;
    private final NotificationService notificationService;
    private final WorkflowExecutionEngine workflowExecutionEngine;

    public TicketService(TicketRepository ticketRepository,
                         TicketCategoryRepository categoryRepository,
                         TicketPriorityRepository priorityRepository,
                         TicketStatusRepository statusRepository,
                         TicketCommentRepository commentRepository,
                         OrganizationRepository organizationRepository,
                         MemberRepository memberRepository,
                         NotificationService notificationService,
                         WorkflowExecutionEngine workflowExecutionEngine) {
        this.ticketRepository = ticketRepository;
        this.categoryRepository = categoryRepository;
        this.priorityRepository = priorityRepository;
        this.statusRepository = statusRepository;
        this.commentRepository = commentRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.notificationService = notificationService;
        this.workflowExecutionEngine = workflowExecutionEngine;
    }

    @Transactional
    public TicketDto createTicket(Long orgId, Long requesterId, TicketDto dto) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Member requester = memberRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("Requester not found"));

        TicketCategory category = null;
        if (dto.categoryId != null) {
            category = categoryRepository.findById(dto.categoryId).orElse(null);
        }
        if (category == null) {
            category = categoryRepository.findByOrganizationAndName(org, "General")
                    .orElseGet(() -> {
                        TicketCategory c = new TicketCategory();
                        c.setOrganization(org);
                        c.setName("General");
                        return categoryRepository.save(c);
                    });
        }

        TicketPriority priority = null;
        if (dto.priorityId != null) {
            priority = priorityRepository.findById(dto.priorityId).orElse(null);
        }
        if (priority == null) {
            // default to lowest sortOrder or create Medium
            List<TicketPriority> list = priorityRepository.findByOrganizationOrderBySortOrderAsc(org);
            if (!list.isEmpty()) {
                priority = list.get(0);
            } else {
                TicketPriority p = new TicketPriority();
                p.setOrganization(org);
                p.setName("Medium");
                p.setSortOrder(2);
                p.setSlaHours(48);
                priority = priorityRepository.save(p);
            }
        }

        TicketStatus status = null;
        if (dto.statusId != null) {
            status = statusRepository.findById(dto.statusId).orElse(null);
        }
        if (status == null) {
            status = statusRepository.findByOrganizationAndName(org, "Open")
                    .orElseGet(() -> {
                        TicketStatus s = new TicketStatus();
                        s.setOrganization(org);
                        s.setName("Open");
                        s.setClosedState(false);
                        return statusRepository.save(s);
                    });
        }

        Ticket ticket = new Ticket();
        ticket.setOrganization(org);
        ticket.setRequester(requester);
        ticket.setTitle(dto.title);
        ticket.setDescription(dto.description);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(status);

        if (dto.dueAt != null) {
            ticket.setDueAt(dto.dueAt);
        } else if (priority.getSlaHours() != null) {
            ticket.setDueAt(OffsetDateTime.now(ZoneOffset.UTC).plusHours(priority.getSlaHours()));
        }

        // simple auto-assignment: assign to requester for now
        ticket.setAssignee(requester);

        Ticket saved = ticketRepository.save(ticket);

        // Notify assignee
        notificationService.notify(org.getOrgId(), saved.getAssignee().getMemberId(),
                "NEW_TICKET", "New ticket assigned",
                "Ticket '" + saved.getTitle() + "' has been created and assigned to you.",
                null);

        // Trigger workflows
        WorkflowExecutionEngine.WorkflowEventContext ctx =
                new WorkflowExecutionEngine.WorkflowEventContext(
                        org.getOrgId(),
                        requesterId,
                        WorkflowEventType.TICKET_CREATED,
                        "TICKET",
                        saved.getTicketId(),
                        java.util.Map.of(
                                "ticketId", saved.getTicketId(),
                                "title", saved.getTitle(),
                                "priority", saved.getPriority().getName(),
                                "status", saved.getStatus().getName()
                        )
                );
        workflowExecutionEngine.handleEvent(ctx);

        return toDto(saved, true);
    }

    @Transactional(readOnly = true)
    public List<TicketDto> listTickets(Long orgId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        return ticketRepository.findByOrganizationOrderByCreatedAtDesc(org)
                .stream().map(t -> toDto(t, false)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TicketDto getTicket(Long orgId, Long ticketId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        if (!ticket.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Ticket does not belong to this organization");
        }
        return toDto(ticket, true);
    }

    @Transactional
    public TicketDto assignTicket(Long orgId, Long ticketId, Long assigneeId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        if (!ticket.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Ticket does not belong to this organization");
        }
        Member assignee = memberRepository.findById(assigneeId)
                .orElseThrow(() -> new RuntimeException("Assignee not found"));
        ticket.setAssignee(assignee);
        Ticket saved = ticketRepository.save(ticket);

        notificationService.notify(org.getOrgId(), assigneeId,
                "TICKET_ASSIGNED", "Ticket assigned",
                "You have been assigned ticket '" + saved.getTitle() + "'", null);

        return toDto(saved, false);
    }

    @Transactional
    public TicketDto updateStatus(Long orgId, Long ticketId, String statusName) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        if (!ticket.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Ticket does not belong to this organization");
        }
        TicketStatus status = statusRepository.findByOrganizationAndName(org, statusName)
                .orElseThrow(() -> new RuntimeException("Status not found"));
        ticket.setStatus(status);
        if (status.isClosedState() && ticket.getResolvedAt() == null) {
            ticket.setResolvedAt(OffsetDateTime.now(ZoneOffset.UTC));
        }
        Ticket saved = ticketRepository.save(ticket);
        return toDto(saved, false);
    }

    @Transactional
    public TicketCommentDto addComment(Long orgId, Long ticketId, Long authorId, TicketCommentDto dto) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        if (!ticket.getOrganization().getOrgId().equals(org.getOrgId())) {
            throw new RuntimeException("Ticket does not belong to this organization");
        }
        Member author = memberRepository.findById(authorId)
                .orElseThrow(() -> new RuntimeException("Author not found"));

        TicketComment comment = new TicketComment();
        comment.setTicket(ticket);
        comment.setAuthor(author);
        comment.setBody(dto.body);
        comment.setInternal(dto.internal);

        TicketComment saved = commentRepository.save(comment);

        TicketCommentDto out = new TicketCommentDto();
        out.commentId = saved.getCommentId();
        out.authorId = author.getMemberId();
        out.authorName = author.getName();
        out.body = saved.getBody();
        out.internal = saved.isInternal();
        out.createdAt = saved.getCreatedAt();
        return out;
    }

    @Transactional(readOnly = true)
    public List<TicketDto> listTicketsForAssignee(Long orgId, Long assigneeId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Member assignee = memberRepository.findById(assigneeId)
                .orElseThrow(() -> new RuntimeException("Assignee not found"));
        return ticketRepository.findByOrganizationAndAssigneeOrderByCreatedAtDesc(org, assignee)
                .stream().map(t -> toDto(t, false)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TicketPriority> listPriorities(Long orgId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        return priorityRepository.findByOrganizationOrderBySortOrderAsc(org);
    }

    @Transactional(readOnly = true)
    public List<TicketStatus> listStatuses(Long orgId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        return statusRepository.findByOrganizationOrderByNameAsc(org);
    }

    @Transactional(readOnly = true)
    public List<TicketCategory> listCategories(Long orgId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        return categoryRepository.findByOrganizationOrderByNameAsc(org);
    }

    private TicketDto toDto(Ticket t, boolean includeComments) {
        TicketDto dto = new TicketDto();
        dto.ticketId = t.getTicketId();
        dto.title = t.getTitle();
        dto.description = t.getDescription();

        if (t.getCategory() != null) {
            dto.categoryId = t.getCategory().getCategoryId();
            dto.categoryName = t.getCategory().getName();
        }
        if (t.getPriority() != null) {
            dto.priorityId = t.getPriority().getPriorityId();
            dto.priorityName = t.getPriority().getName();
            dto.prioritySlaHours = t.getPriority().getSlaHours();
        }
        if (t.getStatus() != null) {
            dto.statusId = t.getStatus().getStatusId();
            dto.statusName = t.getStatus().getName();
            dto.closedState = t.getStatus().isClosedState();
        }
        if (t.getRequester() != null) {
            dto.requesterId = t.getRequester().getMemberId();
            dto.requesterName = t.getRequester().getName();
        }
        if (t.getAssignee() != null) {
            dto.assigneeId = t.getAssignee().getMemberId();
            dto.assigneeName = t.getAssignee().getName();
        }
        dto.dueAt = t.getDueAt();
        dto.createdAt = t.getCreatedAt();
        dto.updatedAt = t.getUpdatedAt();
        dto.resolvedAt = t.getResolvedAt();

        if (includeComments) {
            List<TicketComment> comments = commentRepository.findByTicketOrderByCreatedAtAsc(t);
            dto.comments = comments.stream().map(c -> {
                TicketCommentDto cd = new TicketCommentDto();
                cd.commentId = c.getCommentId();
                cd.authorId = c.getAuthor().getMemberId();
                cd.authorName = c.getAuthor().getName();
                cd.body = c.getBody();
                cd.internal = c.isInternal();
                cd.createdAt = c.getCreatedAt();
                return cd;
            }).collect(Collectors.toList());
        }

        return dto;
    }
}