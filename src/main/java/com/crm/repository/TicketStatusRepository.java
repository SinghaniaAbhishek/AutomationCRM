package com.crm.repository;

import com.crm.entity.Organization;
import com.crm.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketStatusRepository extends JpaRepository<TicketStatus, Long> {

    List<TicketStatus> findByOrganizationOrderByNameAsc(Organization organization);

    Optional<TicketStatus> findByOrganizationAndName(Organization organization, String name);
}