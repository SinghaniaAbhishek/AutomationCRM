package com.crm.service;

import com.crm.entity.Member;
import com.crm.entity.Notification;
import com.crm.entity.Organization;
import com.crm.repository.MemberRepository;
import com.crm.repository.NotificationRepository;
import com.crm.repository.OrganizationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final OrganizationRepository organizationRepository;
    private final MemberRepository memberRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               OrganizationRepository organizationRepository,
                               MemberRepository memberRepository) {
        this.notificationRepository = notificationRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional
    public Notification notify(Long orgId, Long recipientId, String type, String title, String body, String dataJson) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Member member = memberRepository.findById(recipientId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        Notification n = new Notification();
        n.setOrganization(org);
        n.setRecipient(member);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        n.setDataJson(dataJson);
        return notificationRepository.save(n);
    }

    @Transactional
    public void markAsRead(Long orgId, Long recipientId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        if (!n.getOrganization().getOrgId().equals(orgId) ||
                !n.getRecipient().getMemberId().equals(recipientId)) {
            throw new RuntimeException("Not allowed to modify this notification");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public List<Notification> getUnread(Long orgId, Long memberId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        return notificationRepository.findByOrganizationAndRecipientAndReadIsFalseOrderByCreatedAtDesc(org, member);
    }

    @Transactional
    public List<Notification> getAll(Long orgId, Long memberId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        return notificationRepository.findByOrganizationAndRecipientOrderByCreatedAtDesc(org, member);
    }
}
