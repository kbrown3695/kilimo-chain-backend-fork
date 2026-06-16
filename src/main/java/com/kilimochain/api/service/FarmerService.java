package com.kilimochain.api.service;

import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.entity.Farmer.FarmerStatus;
import com.kilimochain.api.repository.FarmerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FarmerService {

    private final FarmerRepository farmerRepository;

    public Farmer registerFarmer(Farmer farmer) {
        if (farmerRepository.existsByPhoneNumber(farmer.getPhoneNumber())) {
            throw new RuntimeException("Farmer with phone number " + farmer.getPhoneNumber() + " already exists");
        }
        log.info("Registering new farmer: {}", farmer.getPhoneNumber());
        return farmerRepository.save(farmer);
    }

    public List<Farmer> getAllFarmers() {
        return farmerRepository.findAll();
    }

    public Optional<Farmer> getFarmerById(Long id) {
        return farmerRepository.findById(id);
    }

    public Optional<Farmer> getFarmerByPhone(String phoneNumber) {
        return farmerRepository.findByPhoneNumber(phoneNumber);
    }

    public Farmer updateFarmer(Long id, Farmer updated) {
        return farmerRepository.findById(id).map(farmer -> {
            farmer.setName(updated.getName());
            farmer.setCounty(updated.getCounty());
            farmer.setLocation(updated.getLocation());
            farmer.setStatus(updated.getStatus());
            log.info("Updated farmer ID: {}", id);
            return farmerRepository.save(farmer);
        }).orElseThrow(() -> new RuntimeException("Farmer not found with id: " + id));
    }

    public Farmer updateStatus(Long id, FarmerStatus status) {
        return farmerRepository.findById(id).map(farmer -> {
            farmer.setStatus(status);
            log.info("Admin updated farmer ID: {} status to: {}", id, status);
            return farmerRepository.save(farmer);
        }).orElseThrow(() -> new RuntimeException("Farmer not found with id: " + id));
    }
}
