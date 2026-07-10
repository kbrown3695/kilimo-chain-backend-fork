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

    public Map<String, Long> getFarmersByCounty() {
        return toMap(farmerRepository.countByCounty());
    }

    public Map<String, Long> getCropDemand() {
        return toMap(buyerRequestRepository.countRequestsByCropName());
    }

    public Map<String, Long> getHarvestsByCounty() {
        return toMap(harvestRepository.countAvailableByCounty());
    }

    public Map<String, Long> getAvailableCrops() {
        return toMap(harvestRepository.countAvailableByCropName());
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            result.put((String) row[0], (Long) row[1]);
        }
        return result;
    }
}
