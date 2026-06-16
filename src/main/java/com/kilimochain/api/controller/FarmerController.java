// ── FarmerController.java ─────────────────────────────────────────
package com.kilimochain.api.controller;
 
import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.service.FarmerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
 
import java.util.List;
 
@RestController
@RequestMapping("/api/farmers")
@RequiredArgsConstructor
@Slf4j
public class FarmerController {
 
    private final FarmerService farmerService;
 
    @PostMapping("/register")
    public ResponseEntity<Farmer> register(@RequestBody Farmer farmer) {
        log.info("POST /api/farmers/register - phone: {}", farmer.getPhoneNumber());
        return ResponseEntity.ok(farmerService.registerFarmer(farmer));
    }
 
    @GetMapping
    public ResponseEntity<List<Farmer>> getAllFarmers() {
        log.info("GET /api/farmers");
        return ResponseEntity.ok(farmerService.getAllFarmers());
    }
 
    @GetMapping("/{id}")
    public ResponseEntity<Farmer> getFarmerById(@PathVariable Long id) {
        log.info("GET /api/farmers/{}", id);
        return farmerService.getFarmerById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
 
    @GetMapping("/phone/{phoneNumber}")
    public ResponseEntity<Farmer> getFarmerByPhone(@PathVariable String phoneNumber) {
        log.info("GET /api/farmers/phone/{}", phoneNumber);
        return farmerService.getFarmerByPhone(phoneNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
 
    @PutMapping("/{id}")
    public ResponseEntity<Farmer> updateFarmer(@PathVariable Long id, @RequestBody Farmer farmer) {
        log.info("PUT /api/farmers/{}", id);
        return ResponseEntity.ok(farmerService.updateFarmer(id, farmer));
    }
}