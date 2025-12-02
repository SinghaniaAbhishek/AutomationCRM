package com.crm.repository;

import com.crm.entity.Member;
import com.crm.entity.Organization;
import com.crm.entity.Ticket;
import com.crm.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByOrganizationOrderByCreatedAtDesc(Organization organization);

    List<Ticket> findByOrganizationAndAssigneeOrderByCreatedAtDesc(Organization organization, Member assignee);

    List<Ticket> findByOrganizationAndStatus(Organization organization, TicketStatus status);

    @Query("SELECT t FROM Ticket t JOIN t.status s WHERE t.organization = :org AND s.closedState = false AND t.dueAt IS NOT NULL AND t.dueAt < :now")
    List<Ticket> findOverdueOpenTickets(@Param("org") Organization organization,
                                        @Param("now") OffsetDateTime now);
}