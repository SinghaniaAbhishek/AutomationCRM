package com.crm.service;

import com.crm.entity.Activity;
import com.crm.entity.Lead;
import com.crm.repository.ActivityRepository;
import com.crm.repository.LeadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;

@Service
public class LeadScoringService {

    private final ActivityRepository activityRepository;
    private final LeadRepository leadRepository;

    public LeadScoringService(ActivityRepository activityRepository,
                              LeadRepository leadRepository) {
        this.activityRepository = activityRepository;
        this.leadRepository = leadRepository;
    }

    @Transactional
    public void recalculateScore(Lead lead) {
        if (lead == null || lead.getLeadId() == null) {
            return;
        }

        int score = 0;

        // +10 if company size > 50
        if (lead.getCompanySize() != null && lead.getCompanySize() > 50) {
            score += 10;
        }

        // +5 if lead source = "Website"
        if (lead.getSource() != null && lead.getSource().equalsIgnoreCase("Website")) {
            score += 5;
        }

        // +20 if email is verified
        if (Boolean.TRUE.equals(lead.getIsVerified())) {
            score += 20;
        }

        // -10 if no activity for 14 days
        List<Activity> activities = activityRepository.findByLead(lead);
        OffsetDateTime cutoff = OffsetDateTime.now(ZoneOffset.UTC).minusDays(14);
        boolean hasRecent = activities.stream()
                .map(Activity::getCreatedAt)
                .filter(d -> d != null)
                .max(Comparator.naturalOrder())
                .map(last -> last.isAfter(cutoff))
                .orElse(false);
        if (!hasRecent) {
            score -= 10;
        }

        lead.setScore(score);
        lead.setQualityLabel(mapQuality(score));
        leadRepository.save(lead);
    }

    private String mapQuality(int score) {
        if (score >= 25) return "Hot";
        if (score >= 10) return "Warm";
        return "Cold";
    }
}