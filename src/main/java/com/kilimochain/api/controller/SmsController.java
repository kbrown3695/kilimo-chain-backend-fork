package com.kilimochain.api.controller;

import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.entity.MarketPrice;
import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.entity.SmsLog.SmsDirection;
import com.kilimochain.api.entity.SmsLog.SmsStatus;
import com.kilimochain.api.repository.SmsLogRepository;
import com.kilimochain.api.service.FarmerService;
import com.kilimochain.api.service.HarvestService;
import com.kilimochain.api.service.MarketPriceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/sms")
@RequiredArgsConstructor
@Slf4j
public class SmsController {

    private final FarmerService farmerService;
    private final HarvestService harvestService;
    private final MarketPriceService marketPriceService;
    private final SmsLogRepository smsLogRepository;

    /**
     * Africa's Talking inbound SMS webhook
     * POST /api/sms/inbound
     * Params: from, to, text, date
     */
    @PostMapping("/inbound")
    public ResponseEntity<String> inbound(
            @RequestParam String from,
            @RequestParam String text,
            @RequestParam(required = false) String date) {

        String phone = from.trim();
        String message = text.trim().toUpperCase();

        log.info("Inbound SMS from: {} | message: {}", phone, message);

        // Log inbound SMS
        saveSmsLog(phone, text, SmsDirection.INBOUND, SmsStatus.DELIVERED);

        String reply = handleKeyword(phone, message);

        // Log outbound reply
        saveSmsLog(phone, reply, SmsDirection.OUTBOUND, SmsStatus.SENT);

        log.info("Outbound reply to {}: {}", phone, reply);
        return ResponseEntity.ok(reply);
    }

    private String handleKeyword(String phone, String message) {

        // ── HELLO ─────────────────────────────────────────────────
        if (message.equals("HELLO")) {
            return "Welcome to KilimoChain! Send: REGISTER, ADD STOCK, MARKET PRICES, VIEW BUYER REQUESTS";
        }

        // ── REGISTER ──────────────────────────────────────────────
        // Format: REGISTER#Name#County#Location
        if (message.startsWith("REGISTER")) {
            return handleRegister(phone, message);
        }

        // ── ADD STOCK ─────────────────────────────────────────────
        // Format: ADD STOCK#CropName#Quantity#Unit#PricePerUnit#County
        if (message.startsWith("ADD STOCK")) {
            return handleAddStock(phone, message);
        }

        // ── MARKET PRICES ─────────────────────────────────────────
        if (message.startsWith("MARKET PRICES")) {
            return handleMarketPrices(message);
        }

        // ── VIEW BUYER REQUESTS ───────────────────────────────────
        if (message.startsWith("VIEW BUYER REQUESTS")) {
            return handleViewRequests(phone);
        }

        return "Unknown command. Send HELLO for available commands.";
    }

    private String handleRegister(String phone, String message) {
        // Already registered?
        if (farmerService.getFarmerByPhone(phone).isPresent()) {
            return "You are already registered on KilimoChain. Send HELLO for commands.";
        }

        // Parse: REGISTER#Name#County#Location
        String[] parts = message.split("#");
        if (parts.length < 4) {
            return "Format: REGISTER#YourName#County#Location  e.g. REGISTER#John Mwangi#Nakuru#Rongai";
        }

        Farmer farmer = new Farmer();
        farmer.setName(parts[1].trim());
        farmer.setCounty(parts[2].trim());
        farmer.setLocation(parts[3].trim());
        farmer.setPhoneNumber(phone);

        try {
            farmerService.registerFarmer(farmer);
            return "Welcome " + parts[1].trim()
                    + "! You are now registered on KilimoChain. Send ADD STOCK to list your harvest.";
        } catch (Exception e) {
            log.error("Registration failed for {}: {}", phone, e.getMessage());
            return "Registration failed. Please try again.";
        }
    }

    private String handleAddStock(String phone, String message) {
        var farmerOpt = farmerService.getFarmerByPhone(phone);
        if (farmerOpt.isEmpty()) {
            return "You are not registered. Send REGISTER#Name#County#Location first.";
        }

        // Parse: ADD STOCK#CropName#Quantity#Unit#PricePerUnit#County
        String[] parts = message.split("#");
        if (parts.length < 6) {
            return "Format: ADD STOCK#Crop#Qty#Unit#PricePerKg#County e.g. ADD STOCK#Maize#100#KG#50#Nakuru";
        }

        try {
            Harvest harvest = new Harvest();
            harvest.setFarmer(farmerOpt.get());
            harvest.setCropName(parts[1].trim());
            harvest.setQuantity(new BigDecimal(parts[2].trim()));
            harvest.setUnit(parts[3].trim());
            harvest.setPricePerUnit(new BigDecimal(parts[4].trim()));
            harvest.setCounty(parts[5].trim());
            harvest.setCategory("General");

            harvestService.addHarvest(harvest);
            return "Stock listed! " + parts[2].trim() + " " + parts[3].trim() +
                    " of " + parts[1].trim() + " at KES " + parts[4].trim() +
                    " per " + parts[3].trim() + " in " + parts[5].trim();
        } catch (Exception e) {
            log.error("Add stock failed for {}: {}", phone, e.getMessage());
            return "Failed to list stock. Check format and try again.";
        }
    }

    private String handleMarketPrices(String message) {
        // Optional county filter: MARKET PRICES#Nakuru
        String[] parts = message.split("#");
        List<MarketPrice> prices;

        if (parts.length > 1) {
            prices = marketPriceService.getPricesByCounty(parts[1].trim());
        } else {
            prices = marketPriceService.getAllPrices();
        }

        if (prices.isEmpty()) {
            return "No market prices available at the moment.";
        }

        String result = prices.stream()
                .limit(5)
                .map(p -> p.getCropName() + ": KES " + p.getPricePerKg() + "/" + p.getUnit())
                .collect(Collectors.joining(", "));

        return "Market Prices: " + result;
    }

    private String handleViewRequests(String phone) {
        var farmerOpt = farmerService.getFarmerByPhone(phone);
        if (farmerOpt.isEmpty()) {
            return "You are not registered. Send REGISTER#Name#County#Location first.";
        }

        var harvests = harvestService.getHarvestsByFarmer(farmerOpt.get().getId());
        if (harvests.isEmpty()) {
            return "You have no listed stock. Send ADD STOCK to list your harvest.";
        }

        long requested = harvests.stream()
                .filter(h -> h.getStatus().name().equals("REQUESTED") ||
                        h.getStatus().name().equals("SOLD"))
                .count();

        return "You have " + requested + " harvest(s) with buyer interest out of " +
                harvests.size() + " listed. Visit KilimoChain dashboard for details.";
    }

    private void saveSmsLog(String phone, String content, SmsDirection direction, SmsStatus status) {
        SmsLog log = new SmsLog();
        log.setPhoneNumber(phone);
        log.setMessageContent(content);
        log.setDirection(direction);
        log.setStatus(status);
        smsLogRepository.save(log);
    }
}