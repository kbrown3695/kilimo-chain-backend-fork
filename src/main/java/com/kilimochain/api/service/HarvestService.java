package com.kilimochain.api.service;

import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.entity.Harvest.HarvestStatus;
import com.kilimochain.api.repository.HarvestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class HarvestService {

    private final HarvestRepository harvestRepository;

    public Harvest addHarvest(Harvest harvest) {
        log.info("Adding harvest: {} for farmer ID: {}", harvest.getCropName(), harvest.getFarmer().getId());
        return harvestRepository.save(harvest);
    }

    public List<Harvest> getAvailableHarvests() {
        return harvestRepository.findByStatus(HarvestStatus.AVAILABLE);
    }

    public List<Harvest> getHarvestsByCounty(String county) {
        return harvestRepository.findByCountyAndStatus(county, HarvestStatus.AVAILABLE);
    }

    public List<Harvest> searchByCrop(String cropName) {
        return harvestRepository.findByCropNameContainingIgnoreCaseAndStatus(cropName, HarvestStatus.AVAILABLE);
    }

    public List<Harvest> getHarvestsByFarmer(Long farmerId) {
        return harvestRepository.findByFarmerId(farmerId);
    }

    public Optional<Harvest> getHarvestById(Long id) {
        return harvestRepository.findById(id);
    }

    public Harvest updateHarvestStatus(Long id, HarvestStatus status) {
        return harvestRepository.findById(id).map(harvest -> {
            harvest.setStatus(status);
            log.info("Updated harvest ID: {} to status: {}", id, status);
            return harvestRepository.save(harvest);
        }).orElseThrow(() -> new RuntimeException("Harvest not found with id: " + id));
    }
}
