package com.kilimochain.api.service;

import com.kilimochain.api.enums.BuyerRequestStatus;
import com.kilimochain.api.enums.HarvestStatus;
import com.kilimochain.api.enums.SmsDirection;
import com.kilimochain.api.enums.TransactionStatus;
import com.kilimochain.api.repository.BuyerRequestRepository;
import com.kilimochain.api.repository.BuyerRepository;
import com.kilimochain.api.repository.FarmerRepository;
import com.kilimochain.api.repository.HarvestRepository;
import com.kilimochain.api.repository.SmsLogRepository;
import com.kilimochain.api.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final FarmerRepository farmerRepository;
    private final BuyerRepository buyerRepository;
    private final HarvestRepository harvestRepository;
    private final BuyerRequestRepository buyerRequestRepository;
    private final TransactionRepository transactionRepository;
    private final SmsLogRepository smsLogRepository;

    @Cacheable(value = "analytics", key = "'summary'")
    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalFarmers", farmerRepository.count());
        summary.put("totalBuyers", buyerRepository.count());
        summary.put("totalHarvests", harvestRepository.count());
        summary.put("availableHarvests", harvestRepository.countByStatus(HarvestStatus.AVAILABLE));
        summary.put("totalBuyerRequests", buyerRequestRepository.count());
        summary.put("pendingRequests", buyerRequestRepository.countByStatus(BuyerRequestStatus.PENDING));
        summary.put("paidRequests", buyerRequestRepository.countByStatus(BuyerRequestStatus.PAID));
        summary.put("totalTransactions", transactionRepository.count());
        summary.put("completedTransactions", transactionRepository.countByStatus(TransactionStatus.COMPLETED));
        summary.put("totalRevenue", transactionRepository.sumCompletedAmount());
        summary.put("totalSmsLogs", smsLogRepository.count());
        summary.put("inboundSms", smsLogRepository.countByDirection(SmsDirection.INBOUND));
        summary.put("outboundSms", smsLogRepository.countByDirection(SmsDirection.OUTBOUND));
        return summary;
    }

    @Cacheable(value = "analytics", key = "'farmersByCounty'")
    public Map<String, Long> getFarmersByCounty() {
        return toMap(farmerRepository.countByCounty());
    }

    @Cacheable(value = "analytics", key = "'cropDemand'")
    public Map<String, Long> getCropDemand() {
        return toMap(buyerRequestRepository.countRequestsByCropName());
    }

    @Cacheable(value = "analytics", key = "'harvestsByCounty'")
    public Map<String, Long> getHarvestsByCounty() {
        return toMap(harvestRepository.countAvailableByCounty());
    }

    @Cacheable(value = "analytics", key = "'availableCrops'")
    public Map<String, Long> getAvailableCrops() {
        return toMap(harvestRepository.countAvailableByCropName());
    }

    @Cacheable(value = "analytics", key = "'revenueAnalytics'")
    public Map<String, Object> getRevenueAnalytics() {
        Map<String, Object> revenue = new LinkedHashMap<>();
        revenue.put("totalRevenue", transactionRepository.sumCompletedAmount());
        revenue.put("completedTransactions", transactionRepository.countByStatus(TransactionStatus.COMPLETED));
        revenue.put("averageTransactionValue", getAverageTransactionValue());
        revenue.put("revenueByTopCrops", toMap(transactionRepository.sumRevenueByTopCrops()));
        return revenue;
    }

    @Cacheable(value = "analytics", key = "'supplyDemandGap'")
    public Map<String, Object> getSupplyDemandGap() {
        Map<String, Object> gap = new LinkedHashMap<>();
        gap.put("highDemandLowSupply", getHighDemandLowSupply());
        gap.put("oversupply", getOversupply());
        gap.put("demandVsSupplyRatio", getDemandVsSupplyRatio());
        return gap;
    }

    @Cacheable(value = "analytics", key = "'conversionMetrics'")
    public Map<String, Object> getConversionMetrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        long totalRequests = buyerRequestRepository.count();
        long completedRequests = buyerRequestRepository.countByStatus(BuyerRequestStatus.PAID);
        double conversionRate = totalRequests > 0 ? (double) completedRequests / totalRequests * 100 : 0;

        metrics.put("totalBuyerRequests", totalRequests);
        metrics.put("completedRequests", completedRequests);
        metrics.put("pendingRequests", buyerRequestRepository.countByStatus(BuyerRequestStatus.PENDING));
        metrics.put("conversionRate", String.format("%.2f%%", conversionRate));
        return metrics;
    }

    @Cacheable(value = "analytics", key = "'activeUsers'")
    public Map<String, Object> getActiveUsers() {
        Map<String, Object> users = new LinkedHashMap<>();
        users.put("totalFarmers", farmerRepository.count());
        users.put("verifiedFarmers", farmerRepository.countByIsVerified(true));
        users.put("totalBuyers", buyerRepository.count());
        users.put("activeFarmersThisMonth", getActiveFarmersThisMonth());
        users.put("activeBuyersThisMonth", getActiveBuyersThisMonth());
        return users;
    }

    @Cacheable(value = "analytics", key = "'harvestPerformance'")
    public Map<String, Object> getHarvestPerformance() {
        Map<String, Object> performance = new LinkedHashMap<>();
        performance.put("totalHarvests", harvestRepository.count());
        performance.put("availableHarvests", harvestRepository.countByStatus(HarvestStatus.AVAILABLE));
        performance.put("soldHarvests", harvestRepository.countByStatus(HarvestStatus.SOLD));
        performance.put("expiredHarvests", harvestRepository.countByStatus(HarvestStatus.EXPIRED));
        performance.put("soldPercentage", getSoldPercentage());
        return performance;
    }

    @Cacheable(value = "analytics", key = "'priceByTopCrops'")
    public Map<String, Long> getPriceByTopCrops() {
        return toMapDouble(harvestRepository.getAveragePriceByTopCrops());
    }

    // ── Helper methods ──

    private BigDecimal getAverageTransactionValue() {
        BigDecimal total = transactionRepository.sumCompletedAmount();
        long count = transactionRepository.countByStatus(TransactionStatus.COMPLETED);
        return count > 0 ? total.divide(new BigDecimal(count), 2, java.math.RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    private Map<String, Object> getHighDemandLowSupply() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Long> demand = getCropDemand();
        Map<String, Long> supply = getAvailableCrops();

        for (String crop : demand.keySet()) {
            long demandCount = demand.get(crop);
            long supplyCount = supply.getOrDefault(crop, 0L);
            if (demandCount > 5 && supplyCount < 5) {
                result.put(crop, "Demand: " + demandCount + ", Supply: " + supplyCount);
            }
        }
        return result;
    }

    private Map<String, Object> getOversupply() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Long> demand = getCropDemand();
        Map<String, Long> supply = getAvailableCrops();

        for (String crop : supply.keySet()) {
            long supplyCount = supply.get(crop);
            long demandCount = demand.getOrDefault(crop, 0L);
            if (supplyCount > 20 && demandCount < 3) {
                result.put(crop, "Supply: " + supplyCount + ", Demand: " + demandCount);
            }
        }
        return result;
    }

    private Map<String, Double> getDemandVsSupplyRatio() {
        Map<String, Double> ratios = new LinkedHashMap<>();
        Map<String, Long> demand = getCropDemand();
        Map<String, Long> supply = getAvailableCrops();

        for (String crop : demand.keySet()) {
            long demandCount = demand.get(crop);
            long supplyCount = supply.getOrDefault(crop, 1L);
            double ratio = (double) demandCount / supplyCount;
            ratios.put(crop, Math.round(ratio * 100.0) / 100.0);
        }
        return ratios;
    }

    private long getActiveFarmersThisMonth() {
        return farmerRepository.countFarmersWithHarvestsThisMonth();
    }

    private long getActiveBuyersThisMonth() {
        return buyerRequestRepository.countActiveBuyersThisMonth();
    }

    private String getSoldPercentage() {
        long total = harvestRepository.count();
        long sold = harvestRepository.countByStatus(HarvestStatus.SOLD);
        if (total == 0) return "0%";
        double percentage = (double) sold / total * 100;
        return String.format("%.1f%%", percentage);
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            result.put((String) row[0], (Long) row[1]);
        }
        return result;
    }

    private Map<String, Long> toMapDouble(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            result.put((String) row[0], Math.round((Double) row[1]));
        }
        return result;
    }
}
