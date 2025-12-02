package com.crm.service;

import com.crm.entity.Deal;
import com.crm.entity.Member;
import com.crm.entity.Organization;
import com.crm.repository.DealRepository;
import com.crm.repository.OrganizationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ForecastService {

    private final DealRepository dealRepository;
    private final OrganizationRepository organizationRepository;

    public ForecastService(DealRepository dealRepository,
                           OrganizationRepository organizationRepository) {
        this.dealRepository = dealRepository;
        this.organizationRepository = organizationRepository;
    }

    @Transactional(readOnly = true)
    public ForecastDto getForecast(Long orgId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new RuntimeException("Organization not found"));

        List<Deal> deals = dealRepository.findByOrganizationWithRelations(org);

        BigDecimal totalOpen = BigDecimal.ZERO;
        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal bestCase = BigDecimal.ZERO;
        BigDecimal worstCase = BigDecimal.ZERO;

        Map<String, BigDecimal> monthly = new HashMap<>();
        Map<Long, OwnerForecast> byOwner = new HashMap<>();

        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("yyyy-MM");

        for (Deal d : deals) {
            if (d.getDealValue() == null) continue;

            boolean isClosedWon = d.getDealStage() != null && d.getDealStage().equalsIgnoreCase("Closed Won");
            boolean isClosedLost = d.getDealStage() != null && d.getDealStage().toLowerCase().contains("closed") && !isClosedWon;

            // Only consider non-lost deals for pipeline
            if (isClosedLost) {
                continue;
            }

            BigDecimal value = d.getDealValue();
            totalOpen = totalOpen.add(value);

            double probability = inferProbability(d);
            BigDecimal prob = BigDecimal.valueOf(probability);
            BigDecimal weightedValue = value.multiply(prob);
            weighted = weighted.add(weightedValue);

            // Best case: sum of all non-lost deals
            bestCase = bestCase.add(value);

            // Worst case: only include high probability deals
            if (probability >= 0.7 || isClosedWon) {
                worstCase = worstCase.add(value);
            }

            if (d.getExpectedCloseDate() != null) {
                String monthKey = d.getExpectedCloseDate().format(monthFmt);
                monthly.merge(monthKey, weightedValue, BigDecimal::add);
            }

            Member owner = d.getMember();
            if (owner != null) {
                OwnerForecast f = byOwner.computeIfAbsent(owner.getMemberId(), id -> {
                    OwnerForecast of = new OwnerForecast();
                    of.memberId = owner.getMemberId();
                    of.memberName = owner.getName();
                    of.weightedPipeline = BigDecimal.ZERO;
                    of.openAmount = BigDecimal.ZERO;
                    return of;
                });
                f.openAmount = f.openAmount.add(value);
                f.weightedPipeline = f.weightedPipeline.add(weightedValue);
            }
        }

        ForecastDto dto = new ForecastDto();
        dto.totalOpenAmount = totalOpen;
        dto.weightedPipeline = weighted;
        dto.bestCase = bestCase;
        dto.worstCase = worstCase;

        dto.monthly = monthly.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new MonthlyForecast(e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        dto.byOwner = new ArrayList<>(byOwner.values());
        return dto;
    }

    private double inferProbability(Deal deal) {
        // If probability is explicitly set, try to parse it as percentage or fraction
        if (deal.getProbability() != null && !deal.getProbability().isBlank()) {
            try {
                String p = deal.getProbability().trim().replace("%", "");
                double v = Double.parseDouble(p);
                if (v > 1.0) v = v / 100.0;
                if (v < 0.0) v = 0.0;
                if (v > 1.0) v = 1.0;
                return v;
            } catch (NumberFormatException ignored) {}
        }

        String stage = deal.getDealStage() != null ? deal.getDealStage().toLowerCase() : "";
        if (stage.contains("closed won")) return 0.95;
        if (stage.contains("closed")) return 0.0;
        if (stage.contains("negotiation")) return 0.7;
        if (stage.contains("proposal") || stage.contains("quote")) return 0.5;
        if (stage.contains("qualification") || stage.contains("demo")) return 0.3;
        return 0.1;
    }

    public static class ForecastDto {
        public BigDecimal totalOpenAmount;
        public BigDecimal weightedPipeline;
        public BigDecimal bestCase;
        public BigDecimal worstCase;
        public List<MonthlyForecast> monthly;
        public List<OwnerForecast> byOwner;
    }

    public static class MonthlyForecast {
        public String month; // yyyy-MM
        public BigDecimal weightedAmount;

        public MonthlyForecast(String month, BigDecimal weightedAmount) {
            this.month = month;
            this.weightedAmount = weightedAmount.setScale(2, RoundingMode.HALF_UP);
        }
    }

    public static class OwnerForecast {
        public Long memberId;
        public String memberName;
        public BigDecimal openAmount;
        public BigDecimal weightedPipeline;
    }
}