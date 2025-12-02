package com.crm.repository;

import com.crm.entity.Organization;
import com.crm.entity.TicketPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketPriorityRepository extends JpaRepository<TicketPriority, Long> {

    List<TicketPriority> findByOrganizationOrderBySortOrderAsc(Organization organization);

    Optional<TicketPriority> findByOrganizationAndName(Organization organization, String name);
}