package com.kilimochain.api.service;

import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.enums.HarvestStatus;
import com.kilimochain.api.exception.ResourceNotFoundException;
import com.kilimochain.api.repository.HarvestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class HarvestService {

    private final HarvestRepository harvestRepository;

    @Transactional
    public Harvest addHarvest(Harvest harvest) {
        log.info("Adding harvest: {} for farmer ID: {}", harvest.getCropName(), harvest.getFarmer().getId());
        if (harvest.getAvailableQuantity() == null) {
            harvest.setAvailableQuantity(harvest.getQuantity());
        }
        return harvestRepository.save(harvest);
    }

    @Transactional(readOnly = true)
    public List<Harvest> getAvailableHarvests() {
        return harvestRepository.findByStatus(HarvestStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<Harvest> getHarvestsByCounty(String county) {
        return harvestRepository.findByCountyAndStatus(county, HarvestStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<Harvest> searchByCrop(String cropName) {
        return harvestRepository.findByCropNameContainingIgnoreCaseAndStatus(cropName, HarvestStatus.AVAILABLE);
    }

    @Transactional(readOnly = true)
    public List<Harvest> getHarvestsByFarmer(Long farmerId) {
        return harvestRepository.findByFarmerId(farmerId);
    }

    @Transactional(readOnly = true)
    public Optional<Harvest> getHarvestById(Long id) {
        return harvestRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Harvest> getHarvestByIdWithFarmer(Long id) {
        return harvestRepository.findByIdWithFarmer(id);
    }

    @Transactional
    public Harvest updateHarvestStatus(Long id, HarvestStatus status) {
        return harvestRepository.findById(id).map(harvest -> {
            harvest.setStatus(status);
            log.info("Updated harvest ID: {} to status: {}", id, status);
            return harvestRepository.save(harvest);
        }).orElseThrow(() -> new ResourceNotFoundException("Harvest not found with id: " + id));
    }

    @Transactional
    public Harvest updateHarvest(Harvest harvest) {
        log.info("Updating harvest ID: {} - Crop: {}, Qty: {}, Unit: {}, Price: {}",
                harvest.getId(), harvest.getCropName(), harvest.getQuantity(),
                harvest.getUnit(), harvest.getPricePerUnit());
        return harvestRepository.save(harvest);
    }

    @Transactional
    public Harvest updateHarvest(Long id, String cropName, BigDecimal quantity, String unit,
            BigDecimal pricePerUnit, BigDecimal pricePerKg,
            BigDecimal quantityKg, String county, String category) {
        return harvestRepository.findById(id).map(harvest -> {
            if (cropName != null)
                harvest.setCropName(cropName);
            if (quantity != null)
                harvest.setQuantity(quantity);
            if (unit != null)
                harvest.setUnit(unit);
            if (pricePerUnit != null)
                harvest.setPricePerUnit(pricePerUnit);
            if (pricePerKg != null)
                harvest.setPricePerKg(pricePerKg);
            if (quantityKg != null)
                harvest.setQuantityKg(quantityKg);
            if (county != null)
                harvest.setCounty(county);
            if (category != null)
                harvest.setCategory(category);
            log.info("Updated harvest ID: {}", id);
            return harvestRepository.save(harvest);
        }).orElseThrow(() -> new ResourceNotFoundException("Harvest not found with id: " + id));
    }

    @Transactional
    public void deleteHarvest(Long id) {
        if (!harvestRepository.existsById(id)) {
            throw new ResourceNotFoundException("Harvest not found with id: " + id);
        }
        harvestRepository.deleteById(id);
        log.info("Deleted harvest ID: {}", id);
    }
}