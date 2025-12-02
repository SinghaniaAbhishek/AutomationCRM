package com.crm.repository;

import com.crm.entity.Organization;
import com.crm.entity.TicketCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketCategoryRepository extends JpaRepository<TicketCategory, Long> {

    List<TicketCategory> findByOrganizationOrderByNameAsc(Organization organization);

    Optional<TicketCategory> findByOrganizationAndName(Organization organization, String name);
}