package com.crm.service;

import com.crm.entity.Organization;
import com.crm.entity.Ticket;
import com.crm.entity.TicketPriority;
import com.crm.repository.OrganizationRepository;
import com.crm.repository.TicketPriorityRepository;
import com.crm.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Component
public class TicketSlaScheduler {

    private static final Logger log = LoggerFactory.getLogger(TicketSlaScheduler.class);

    private final OrganizationRepository organizationRepository;
    private final TicketRepository ticketRepository;
    private final TicketPriorityRepository priorityRepository;
    private final NotificationService notificationService;

    public TicketSlaScheduler(OrganizationRepository organizationRepository,
                              TicketRepository ticketRepository,
                              TicketPriorityRepository priorityRepository,
                              NotificationService notificationService) {
        this.organizationRepository = organizationRepository;
        this.ticketRepository = ticketRepository;
        this.priorityRepository = priorityRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 */10 * * * *") // every 10 minutes
    @Transactional
    public void checkOverdueTickets() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        List<Organization> orgs = organizationRepository.findAll();
        for (Organization org : orgs) {
            List<Ticket> overdue = ticketRepository.findOverdueOpenTickets(org, now);
            if (overdue.isEmpty()) continue;

            List<TicketPriority> priorities = priorityRepository.findByOrganizationOrderBySortOrderAsc(org);
            for (Ticket ticket : overdue) {
                try {
                    escalateTicket(ticket, priorities);
                } catch (Exception e) {
                    log.warn("Failed to escalate ticket {}: {}", ticket.getTicketId(), e.getMessage());
                }
            }
        }
    }

    private void escalateTicket(Ticket ticket, List<TicketPriority> priorities) {
        if (priorities == null || priorities.isEmpty() || ticket.getPriority() == null) {
            return;
        }
        TicketPriority current = ticket.getPriority();
        int idx = -1;
        for (int i = 0; i < priorities.size(); i++) {
            if (priorities.get(i).getPriorityId().equals(current.getPriorityId())) {
                idx = i;
                break;
            }
        }
        if (idx == -1 || idx == priorities.size() - 1) {
            // already highest or not found
            return;
        }
        TicketPriority higher = priorities.get(idx + 1);
        ticket.setPriority(higher);
        ticketRepository.save(ticket);

        if (ticket.getAssignee() != null) {
            notificationService.notify(ticket.getOrganization().getOrgId(), ticket.getAssignee().getMemberId(),
                    "TICKET_ESCALATED", "Ticket priority escalated",
                    "Ticket '" + ticket.getTitle() + "' priority escalated to " + higher.getName(),
                    null);
        }
    }
}