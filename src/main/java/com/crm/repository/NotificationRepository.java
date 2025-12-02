package com.crm.repository;

import com.crm.entity.Member;
import com.crm.entity.Notification;
import com.crm.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByOrganizationAndRecipientAndReadIsFalseOrderByCreatedAtDesc(
            Organization organization,
            Member recipient
    );

    List<Notification> findByOrganizationAndRecipientOrderByCreatedAtDesc(
            Organization organization,
            Member recipient
    );
}
