package com.crm.entity;

import jakarta.persistence.*;

/**
 * Ticket workflow/status entity (e.g. Open, In Progress, Closed).
 */
@Entity
@Table(name = "ticket_statuses")
public class TicketStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "status_id")
    private Long statusId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "org_id", nullable = false)
    private Organization organization;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "is_closed_state", nullable = false)
    private boolean closedState = false;

    public Long getStatusId() { return statusId; }
    public void setStatusId(Long statusId) { this.statusId = statusId; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization organization) { this.organization = organization; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isClosedState() { return closedState; }
    public void setClosedState(boolean closedState) { this.closedState = closedState; }
}