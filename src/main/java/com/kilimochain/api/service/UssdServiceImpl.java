package com.kilimochain.api.service;

import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.enums.SmsDirection;
import com.kilimochain.api.enums.SmsStatus;
import com.kilimochain.api.enums.HarvestStatus;
import com.kilimochain.api.repository.SmsLogRepository;
import com.kilimochain.api.service.UssdSessionStore.Session;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class UssdServiceImpl implements UssdService {

    private final FarmerService farmerService;
    private final HarvestService harvestService;
    private final MarketPriceService marketPriceService;
    private final SmsLogRepository smsLogRepository;
    private final SmsRateLimiter smsRateLimiter;
    private final UssdSessionStore sessionStore;
    private final TiaraNotificationService notificationService;

    // ── menus ────────────────────────────────────────────────────────

    private static final String MAIN_MENU = "CON Welcome to Kilimo-Chain\n\n" +
            "1. Register\n" +
            "2. My Profile\n" +
            "3. Add Harvest\n" +
            "4. My Harvests\n" +
            "5. Market Prices\n" +
            "6. Help";

    // ── validation constants ─────────────────────────────────────────

    private static final Set<String> KENYAN_COUNTIES = Set.of(
            "nairobi", "mombasa", "kwale", "kilifi", "tana river", "lamu", "taita taveta",
            "garissa", "wajir", "mandera", "marsabit", "isiolo", "meru", "tharaka nithi",
            "embu", "kitui", "machakos", "makueni", "nyandarua", "nyeri", "kirinyaga",
            "murang'a", "kiambu", "turkana", "west pokot", "samburu", "trans nzoia",
            "uasin gishu", "elgeyo marakwet", "nandi", "baringo", "laikipia", "nakuru",
            "narok", "kajiado", "kericho", "bomet", "kakamega", "vihiga", "bungoma",
            "busia", "siaya", "kisumu", "homa bay", "migori", "kisii", "nyamira");

    private static final Set<String> VALID_UNITS = Set.of("KG", "BAGS", "TONS");

    // ── entry point ──────────────────────────────────────────────────

    @Override
    public String processRequest(String sessionId, String serviceCode, String msisdn, String input) {
        log.info("USSD: session={} msisdn={} input={}", sessionId, msisdn, input);

        if (!smsRateLimiter.isAllowed(msisdn)) {
            return "END Too many requests. Please wait a minute.";
        }

        saveUssdLog(msisdn, input, SmsDirection.INBOUND, SmsStatus.DELIVERED);

        Session session = sessionStore.get(sessionId);

        String response;
        if (input == null || input.trim().isEmpty()) {
            session.reset();
            response = MAIN_MENU;
        } else {
            String[] parts = input.split("\\*");
            String last = parts[parts.length - 1].trim();
            response = route(sessionId, session, msisdn, last);
        }

        saveUssdLog(msisdn, response, SmsDirection.OUTBOUND, SmsStatus.SENT);
        log.info("USSD → {}: {}", msisdn, response);
        return response;
    }

    // ── router ───────────────────────────────────────────────────────

    private String route(String sessionId, Session session, String msisdn, String last) {

        if (session.flow.isEmpty()) {
            return handleMainMenu(session, msisdn, last);
        }

        if ("00".equals(last)) {
            session.reset();
            return MAIN_MENU;
        }

        if ("0".equals(last)) {
            return goBack(sessionId, session);
        }

        return switch (session.flow) {
            case "LANGUAGE" -> languageStep(sessionId, session, msisdn, last);
            case "REGISTER" -> registerStep(sessionId, session, msisdn, last);
            case "HARVEST" -> harvestStep(sessionId, session, msisdn, last);
            case "MY_HARVESTS" -> myHarvestsStep(sessionId, session, msisdn, last);
            case "EDIT_HARVEST" -> editHarvestStep(sessionId, session, msisdn, last);
            case "REMOVE_HARVEST" -> removeHarvestStep(sessionId, session, msisdn, last);
            default -> {
                session.reset();
                yield MAIN_MENU;
            }
        };
    }

    private String handleMainMenu(Session session, String msisdn, String input) {
        return switch (input) {
            case "1" -> {
                session.flow = "LANGUAGE";
                session.step = 1;
                yield languageSelection(session);
            }
            case "2" -> profileResponse(msisdn);
            case "3" -> {
                var farmerOpt = farmerService.getFarmerByPhone(msisdn);
                if (farmerOpt.isEmpty())
                    yield "END Please register first (option 1).";
                session.flow = "HARVEST";
                session.step = 1;
                yield prompt(session);
            }
            case "4" -> {
                var farmerOpt = farmerService.getFarmerByPhone(msisdn);
                if (farmerOpt.isEmpty())
                    yield "END Please register first (option 1).";
                session.flow = "MY_HARVESTS";
                session.step = 1;
                yield myHarvestsList(session, msisdn);
            }
            case "5" -> marketPricesResponse();
            case "6" -> helpResponse();
            default -> "CON Invalid option.\n\n" + MAIN_MENU.replace("CON ", "");
        };
    }

    // ── LANGUAGE SELECTION flow ─────────────────────────────────────

    private String languageSelection(Session session) {
        return "CON Select Language:\n\n" +
                "1. English\n" +
                "2. Swahili (Kiswahili)\n\n" +
                "0. Back\n" +
                "00. Main Menu";
    }

    private String languageStep(String sessionId, Session session, String msisdn, String last) {
        return switch (last) {
            case "1" -> {
                session.data.put("language", "EN");
                session.flow = "REGISTER";
                session.step = 1;
                yield prompt(session);
            }
            case "2" -> {
                session.data.put("language", "SW");
                session.flow = "REGISTER";
                session.step = 1;
                yield prompt(session);
            }
            default -> {
                session.reset();
                yield MAIN_MENU;
            }
        };
    }

    // ── back navigation ───────────────────────────────────────────────

    private String goBack(String sessionId, Session session) {
        // LANGUAGE: step 1 → main menu
        if ("LANGUAGE".equals(session.flow)) {
            session.reset();
            return MAIN_MENU;
        }

        // REGISTER: step 1 → language selection, step 2+ → step-1
        if ("REGISTER".equals(session.flow)) {
            if (session.step <= 1) {
                session.flow = "LANGUAGE";
                session.step = 1;
                return languageSelection(session);
            }
            session.step--;
            session.data.remove(dataKey(session.flow, session.step + 1));
            return prompt(session);
        }

        // MY_HARVESTS: step 1 (list) → main menu, step 2 (detail) → list
        if ("MY_HARVESTS".equals(session.flow)) {
            if (session.step <= 1) {
                session.reset();
                return MAIN_MENU;
            }
            session.step = 1;
            return myHarvestsList(session, null);
        }

        // EDIT_HARVEST: step 1 (field select) → harvest detail; step 2+ → step 1
        if ("EDIT_HARVEST".equals(session.flow)) {
            if (session.step <= 1) {
                session.flow = "MY_HARVESTS";
                session.step = 2;
                return buildHarvestDetailScreen(session);
            }
            session.step = 1;
            session.data.remove("editField");
            session.data.remove("newQuantity");
            session.data.remove("newPrice");
            session.data.remove("newUnit");
            session.data.remove("newBagWeight");
            return buildEditFieldScreen(session);
        }

        // REMOVE_HARVEST: any step → harvest detail
        if ("REMOVE_HARVEST".equals(session.flow)) {
            session.flow = "MY_HARVESTS";
            session.step = 2;
            return buildHarvestDetailScreen(session);
        }

        // Standard flows (HARVEST)
        if (session.step <= 1) {
            session.reset();
            return MAIN_MENU;
        }
        session.step--;
        if ("HARVEST".equals(session.flow) && session.step == 4) {
            String unit = session.data.get(dataKey("HARVEST", 3));
            if (unit == null || !"BAGS".equals(unit))
                session.step = 3;
        }
        session.data.remove(dataKey(session.flow, session.step + 1));
        if ("HARVEST".equals(session.flow) && session.step <= 3)
            session.data.remove("bagWeight");
        if ("HARVEST".equals(session.flow) && session.step == 6)
            return harvestConfirmation(session);
        return prompt(session);
    }

    private String buildHarvestDetailScreen(Session session) {
        String crop = session.data.getOrDefault("selectedHarvestCrop", "Harvest");
        String qty = session.data.getOrDefault("selectedHarvestQty", "?");
        String unit = session.data.getOrDefault("selectedHarvestUnit", "");
        String price = session.data.getOrDefault("selectedHarvestPrice", "?");
        return "CON " + crop + ":\n" +
                "Quantity: " + qty + " " + unit + "\n" +
                "Price: KES " + price + "/" + unit + "\n\n" +
                "1. Edit Harvest\n" +
                "2. Request Removal\n" +
                "0. Back\n" +
                "00. Main Menu";
    }

    private String buildEditFieldScreen(Session session) {
        String crop = session.data.getOrDefault("selectedHarvestCrop", "Harvest");
        String qty = session.data.getOrDefault("selectedHarvestQty", "?");
        String unit = session.data.getOrDefault("selectedHarvestUnit", "");
        String price = session.data.getOrDefault("selectedHarvestPrice", "?");
        return "CON Edit " + crop + ":\n\n" +
                "1. Edit Quantity (" + qty + " " + unit + ")\n" +
                "2. Edit Price (KES " + price + "/" + unit + ")\n" +
                "3. Edit Unit (" + unit + ")\n\n" +
                "0. Back\n" +
                "00. Main Menu";
    }

    // ── REGISTER flow ────────────────────────────────────────────────

    private String registerStep(String sessionId, Session session, String msisdn, String last) {
        String lang = session.data.getOrDefault("language", "EN");
        return switch (session.step) {

            case 1 -> {
                String err = validateName(last, lang);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 1), last);
                session.step = 2;
                yield prompt(session);
            }

            case 2 -> {
                String err = validateCounty(last, lang);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 2), last.trim());
                session.step = 3;
                yield prompt(session);
            }

            case 3 -> {
                String err = validateLocation(last, lang);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 3), last.trim());
                session.step = 4;
                yield prompt(session);
            }

            case 4 -> {
                String err = validateIdNumber(last, lang);
                if (err != null)
                    yield error(err, session);
                if (farmerService.getFarmerByPhone(msisdn).isPresent()) {
                    sessionStore.end(sessionId);
                    yield "SW".equals(lang)
                        ? "END Tayari umejisajili kwenye KilimoChain."
                        : "END You are already registered on KilimoChain.";
                }
                Farmer farmer = new Farmer();
                farmer.setName(session.data.get(dataKey("REGISTER", 1)));
                farmer.setCounty(session.data.get(dataKey("REGISTER", 2)));
                farmer.setLocation(session.data.get(dataKey("REGISTER", 3)));
                farmer.setIdNumber(last.trim());
                farmer.setPhoneNumber(msisdn);
                try {
                    farmerService.registerFarmer(farmer);
                    sessionStore.end(sessionId);
                    yield "SW".equals(lang)
                        ? "END Usajili umefanikiwa!\nKaribuni, " + farmer.getName() + "."
                        : "END Registration successful!\nWelcome, " + farmer.getName() + ".";
                } catch (RuntimeException ex) {
                    sessionStore.end(sessionId);
                    yield "END " + ex.getMessage();
                } catch (Exception ex) {
                    sessionStore.end(sessionId);
                    yield "SW".equals(lang)
                        ? "END Usajili haukufanikiwa. Tafadhali jaribu tena."
                        : "END Registration failed. Please try again.";
                }
            }

            default -> {
                session.reset();
                yield MAIN_MENU;
            }
        };
    }

    // ── HARVEST flow ─────────────────────────────────────────────────

    private String harvestStep(String sessionId, Session session, String msisdn, String last) {
        return switch (session.step) {

            case 1 -> {
                String err = validateCropName(last);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 1), last.trim());
                session.step = 2;
                yield prompt(session);
            }

            case 2 -> {
                String qty = cleanNumeric(last);
                String err = validateQuantity(qty);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 2), qty);
                session.step = 3;
                yield prompt(session);
            }

            case 3 -> {
                String normalized = normalizeUnit(last);
                String err = validateUnit(normalized);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 3), normalized);
                session.step = "BAGS".equals(normalized) ? 4 : 5;
                yield prompt(session);
            }

            case 4 -> {
                String wt = cleanNumeric(last);
                String err = validateBagWeight(wt);
                if (err != null)
                    yield error(err, session);
                session.data.put("bagWeight", wt);
                session.step = 5;
                yield prompt(session);
            }

            case 5 -> {
                String price = cleanNumeric(last);
                String err = validatePrice(price);
                if (err != null)
                    yield error(err, session);
                session.data.put(dataKey(session.flow, 5), price);
                session.step = 6;
                yield harvestConfirmation(session);
            }

            case 6 -> {
                if (!"1".equals(last))
                    yield harvestConfirmation(session);
                var farmerOpt = farmerService.getFarmerByPhone(msisdn);
                if (farmerOpt.isEmpty()) {
                    sessionStore.end(sessionId);
                    yield "END Please register first (dial *384# → option 1).";
                }
                try {
                    String unitVal = session.data.get(dataKey("HARVEST", 3));
                    BigDecimal qty = new BigDecimal(session.data.get(dataKey("HARVEST", 2)));
                    BigDecimal price = new BigDecimal(session.data.get(dataKey("HARVEST", 5)));
                    BigDecimal bagWt = bagWeight(session, unitVal);
                    Harvest harvest = new Harvest();
                    harvest.setFarmer(farmerOpt.get());
                    harvest.setCropName(session.data.get(dataKey("HARVEST", 1)));
                    harvest.setQuantity(qty);
                    harvest.setUnit(unitVal);
                    harvest.setPricePerUnit(price);
                    harvest.setPricePerKg(toPricePerKg(price, unitVal, bagWt));
                    harvest.setQuantityKg(toQuantityKg(qty, unitVal, bagWt));
                    harvest.setCounty(farmerOpt.get().getCounty());
                    harvest.setCategory("General");
                    harvestService.addHarvest(harvest);
                    sessionStore.end(sessionId);
                    yield "END Harvest saved!\n" +
                            qty.stripTrailingZeros().toPlainString() + " " + unitVal +
                            " of " + harvest.getCropName() +
                            " @ KES " + price.stripTrailingZeros().toPlainString() + "/unit.";
                } catch (Exception ex) {
                    sessionStore.end(sessionId);
                    yield "END Failed to save harvest. Please try again.";
                }
            }

            default -> {
                session.reset();
                yield MAIN_MENU;
            }
        };
    }

    // ── MY HARVESTS flow ─────────────────────────────────────────────

    private String myHarvestsList(Session session, String msisdn) {
        if (msisdn == null) {
            if (session == null) {
                return "END Session expired. Please dial *384# again.";
            }
            msisdn = session.data.get("farmerPhone");
        }
        if (msisdn == null) {
            return "END Session expired. Please dial *384# again.";
        }
        if (session == null) {
            return "END Session expired. Please dial *384# again.";
        }

        var farmerOpt = farmerService.getFarmerByPhone(msisdn);
        if (farmerOpt.isEmpty()) {
            return "END Please register first (option 1).";
        }

        var harvests = harvestService.getHarvestsByFarmer(farmerOpt.get().getId());
        if (harvests.isEmpty()) {
            session.data.put("noHarvests", "true");
            return "END No harvests yet. Select 3 to add one.";
        }

        session.data.put("farmerPhone", msisdn);
        session.data.put("harvestCount", String.valueOf(harvests.size()));

        StringBuilder sb = new StringBuilder("CON Select harvest:\n");
        int limit = Math.min(harvests.size(), 4);
        for (int i = 0; i < limit; i++) {
            Harvest h = harvests.get(i);
            int idx = i + 1;
            sb.append(idx).append(". ").append(truncate(h.getCropName(), 10))
                    .append(": ").append(h.getQuantity().stripTrailingZeros().toPlainString())
                    .append(" ").append(h.getUnit())
                    .append(" @").append(h.getPricePerUnit().stripTrailingZeros().toPlainString())
                    .append("\n");
            session.data.put("harvest_" + idx, String.valueOf(h.getId()));
        }
        session.data.put("harvestCount", String.valueOf(limit));
        sb.append("0. Back  00. Menu");

        return sb.toString();
    }

    private String myHarvestsStep(String sessionId, Session session, String msisdn, String last) {
        if ("0".equals(last)) {
            session.reset();
            return MAIN_MENU;
        }
        if ("00".equals(last)) {
            session.reset();
            return MAIN_MENU;
        }

        if (session.step == 1) {
            try {
                int idx = Integer.parseInt(last);
                String harvestIdStr = session.data.get("harvest_" + idx);
                if (harvestIdStr == null) {
                    return "CON Invalid selection.\n\n" + myHarvestsList(session, msisdn);
                }

                Long harvestId = Long.parseLong(harvestIdStr);
                var harvestOpt = harvestService.getHarvestById(harvestId);
                if (harvestOpt.isEmpty()) {
                    return "END Harvest no longer exists.";
                }

                Harvest harvest = harvestOpt.get();
                session.data.put("selectedHarvestId", harvestIdStr);
                session.data.put("selectedHarvestCrop", harvest.getCropName());
                session.data.put("selectedHarvestQty", harvest.getQuantity().toPlainString());
                session.data.put("selectedHarvestUnit", harvest.getUnit());
                session.data.put("selectedHarvestPrice", harvest.getPricePerUnit().toPlainString());

                session.step = 2;

                return "CON " + harvest.getCropName() + ":\n" +
                        "Quantity: " + harvest.getQuantity().stripTrailingZeros().toPlainString() + " "
                        + harvest.getUnit() + "\n" +
                        "Price: KES " + harvest.getPricePerUnit().stripTrailingZeros().toPlainString() + "/"
                        + harvest.getUnit() + "\n\n" +
                        "1. Edit Harvest\n" +
                        "2. Request Removal\n" +
                        "0. Back\n" +
                        "00. Main Menu";

            } catch (NumberFormatException e) {
                return "CON Invalid option.\n\n" + myHarvestsList(session, msisdn);
            }
        } else if (session.step == 2) {
            switch (last) {
                case "1":
                    session.flow = "EDIT_HARVEST";
                    session.step = 1;
                    return buildEditFieldScreen(session);

                case "2":
                    session.flow = "REMOVE_HARVEST";
                    session.step = 1;
                    String cropName = session.data.getOrDefault("selectedHarvestCrop", "this harvest");
                    return "CON Confirm removal request for " + cropName + ":\n\n" +
                            "This will notify admin to remove this harvest\n" +
                            "from the marketplace.\n\n" +
                            "1. Confirm Request\n" +
                            "2. Cancel\n" +
                            "0. Back\n" +
                            "00. Main Menu";

                case "0":
                    session.step = 1;
                    return myHarvestsList(session, msisdn);

                case "00":
                    session.reset();
                    return MAIN_MENU;

                default:
                    return buildHarvestDetailScreen(session);
            }
        }

        session.reset();
        return MAIN_MENU;
    }

    // ── EDIT HARVEST flow ────────────────────────────────────────────

    private String editHarvestStep(String sessionId, Session session, String msisdn, String last) {
        if (session.step == 1) {
            switch (last) {
                case "1":
                    session.data.put("editField", "quantity");
                    session.step = 2;
                    return "CON Enter new quantity for " +
                            session.data.get("selectedHarvestCrop") + ":\n" +
                            "(Current: " + session.data.get("selectedHarvestQty") + " " +
                            session.data.get("selectedHarvestUnit") + ")\n\n" +
                            "0. Back\n00. Main Menu";

                case "2":
                    session.data.put("editField", "price");
                    session.step = 2;
                    return "CON Enter new price per " +
                            session.data.get("selectedHarvestUnit") + " for " +
                            session.data.get("selectedHarvestCrop") + ":\n" +
                            "(Current: KES " + session.data.get("selectedHarvestPrice") + ")\n\n" +
                            "0. Back\n00. Main Menu";

                case "3":
                    session.data.put("editField", "unit");
                    session.step = 2;
                    return "CON Select new unit for " +
                            session.data.get("selectedHarvestCrop") + ":\n" +
                            "(Current: " + session.data.get("selectedHarvestUnit") + ")\n\n" +
                            "1. KG\n2. BAGS\n3. TONS\n\n" +
                            "0. Back\n00. Main Menu";

                case "0":
                    session.flow = "MY_HARVESTS";
                    session.step = 2;
                    return buildHarvestDetailScreen(session);

                case "00":
                    session.reset();
                    return MAIN_MENU;

                default:
                    return "CON Invalid option.\n\n" + buildEditFieldScreen(session);
            }
        }

        // Step 2+ continues...
        String harvestIdStr = session.data.get("selectedHarvestId");
        if (harvestIdStr == null) {
            session.reset();
            return "END Session expired. Please start again.";
        }

        Long harvestId = Long.parseLong(harvestIdStr);
        var harvestOpt = harvestService.getHarvestById(harvestId);
        if (harvestOpt.isEmpty()) {
            session.reset();
            return "END Harvest no longer exists.";
        }

        Harvest harvest = harvestOpt.get();
        String field = session.data.get("editField");

        if (session.step == 2) {
            if ("quantity".equals(field)) {
                String qty = cleanNumeric(last);
                String err = validateQuantity(qty);
                if (err != null) {
                    return "CON " + err + "\n\n" +
                            "Enter new quantity:\n" +
                            "0. Back\n00. Main Menu";
                }
                BigDecimal newQty = new BigDecimal(qty);
                session.data.put("newQuantity", qty);
                session.step = 3;
                return "CON Confirm changes for " + harvest.getCropName() + ":\n" +
                        "Quantity: " + harvest.getQuantity().stripTrailingZeros().toPlainString() +
                        " " + harvest.getUnit() + " → " + newQty.stripTrailingZeros().toPlainString() +
                        " " + harvest.getUnit() + "\n\n" +
                        "1. Confirm\n" +
                        "2. Cancel\n" +
                        "0. Back\n00. Main Menu";

            } else if ("price".equals(field)) {
                String price = cleanNumeric(last);
                String err = validatePrice(price);
                if (err != null) {
                    return "CON " + err + "\n\n" +
                            "Enter new price:\n" +
                            "0. Back\n00. Main Menu";
                }
                BigDecimal newPrice = new BigDecimal(price);
                session.data.put("newPrice", price);
                session.step = 3;
                return "CON Confirm changes for " + harvest.getCropName() + ":\n" +
                        "Price: KES " + harvest.getPricePerUnit().stripTrailingZeros().toPlainString() +
                        "/" + harvest.getUnit() + " → KES " + newPrice.stripTrailingZeros().toPlainString() +
                        "/" + harvest.getUnit() + "\n\n" +
                        "1. Confirm\n" +
                        "2. Cancel\n" +
                        "0. Back\n00. Main Menu";

            } else if ("unit".equals(field)) {
                String normalized = normalizeUnit(last);
                String err = validateUnit(normalized);
                if (err != null) {
                    return "CON " + err + "\n\n" +
                            "Select unit:\n" +
                            "1. KG\n2. BAGS\n3. TONS\n\n" +
                            "0. Back\n00. Main Menu";
                }
                session.data.put("newUnit", normalized);

                if ("BAGS".equals(normalized)) {
                    session.step = 4;
                    return "CON Enter bag weight in KG:\n" +
                            "(e.g. 90 for 90kg bag)\n\n" +
                            "0. Back\n00. Main Menu";
                } else {
                    session.step = 3;
                    BigDecimal bagWt = "KG".equals(normalized) ? BigDecimal.ONE : BigDecimal.valueOf(1000);
                    return confirmUnitChange(session, harvest, normalized, bagWt);
                }
            }
        }

        if (session.step == 3) {
            if ("1".equals(last)) {
                return saveEditChanges(sessionId, session, msisdn);
            } else if ("2".equals(last) || "0".equals(last)) {
                session.flow = "MY_HARVESTS";
                session.step = 2;
                return buildHarvestDetailScreen(session);
            } else if ("00".equals(last)) {
                session.reset();
                return MAIN_MENU;
            } else {
                return "CON Invalid option.\n\n" +
                        "1. Confirm\n" +
                        "2. Cancel\n" +
                        "0. Back\n00. Main Menu";
            }
        }

        if (session.step == 4) {
            String wt = cleanNumeric(last);
            String err = validateBagWeight(wt);
            if (err != null) {
                return "CON " + err + "\n\n" +
                        "Enter bag weight in KG:\n" +
                        "0. Back\n00. Main Menu";
            }
            BigDecimal bagWt = new BigDecimal(wt);
            session.data.put("newBagWeight", wt);
            session.step = 3;
            return confirmUnitChange(session, harvest, session.data.get("newUnit"), bagWt);
        }

        session.reset();
        return MAIN_MENU;
    }

    private String confirmUnitChange(Session session, Harvest harvest, String newUnit, BigDecimal bagWt) {
        String oldUnit = harvest.getUnit();
        BigDecimal oldQty = harvest.getQuantity();
        BigDecimal oldPrice = harvest.getPricePerUnit();

        BigDecimal oldKgQty = toQuantityKg(oldQty, oldUnit,
                "BAGS".equals(oldUnit) ? new BigDecimal(session.data.getOrDefault("oldBagWeight", "90"))
                        : BigDecimal.ONE);
        BigDecimal newQty = toQuantityKg(BigDecimal.ONE, newUnit, bagWt);
        newQty = oldKgQty.divide(newQty, 2, java.math.RoundingMode.HALF_UP);

        session.data.put("newQuantity", newQty.toPlainString());
        session.data.put("newPrice", oldPrice.toPlainString());

        return "CON Confirm unit change for " + harvest.getCropName() + ":\n" +
                oldQty.stripTrailingZeros().toPlainString() + " " + oldUnit +
                " → " + newQty.stripTrailingZeros().toPlainString() + " " + newUnit + "\n" +
                "(" + oldKgQty.stripTrailingZeros().toPlainString() + " KG)\n\n" +
                "1. Confirm\n" +
                "2. Cancel\n" +
                "0. Back\n00. Main Menu";
    }

    private String saveEditChanges(String sessionId, Session session, String msisdn) {
        try {
            String harvestIdStr = session.data.get("selectedHarvestId");
            if (harvestIdStr == null) {
                session.reset();
                return "END Session expired. Please try again.";
            }

            Long harvestId = Long.parseLong(harvestIdStr);
            var harvestOpt = harvestService.getHarvestById(harvestId);
            if (harvestOpt.isEmpty()) {
                session.reset();
                return "END Harvest no longer exists.";
            }

            Harvest harvest = harvestOpt.get();
            String field = session.data.get("editField");

            if ("quantity".equals(field)) {
                BigDecimal newQty = new BigDecimal(session.data.get("newQuantity"));
                BigDecimal bagWt = deriveEffectiveBagWeight(harvest);
                harvest.setQuantity(newQty);
                harvest.setQuantityKg(toQuantityKg(newQty, harvest.getUnit(), bagWt));
            } else if ("price".equals(field)) {
                BigDecimal newPrice = new BigDecimal(session.data.get("newPrice"));
                BigDecimal bagWt = deriveEffectiveBagWeight(harvest);
                harvest.setPricePerUnit(newPrice);
                harvest.setPricePerKg(toPricePerKg(newPrice, harvest.getUnit(), bagWt));
            } else if ("unit".equals(field)) {
                String newUnit = session.data.get("newUnit");
                BigDecimal newQty = new BigDecimal(session.data.get("newQuantity"));
                BigDecimal newPrice = new BigDecimal(session.data.get("newPrice"));
                BigDecimal bagWt = new BigDecimal(session.data.getOrDefault("newBagWeight", "90"));
                harvest.setUnit(newUnit);
                harvest.setQuantity(newQty);
                harvest.setPricePerUnit(newPrice);
                harvest.setPricePerKg(toPricePerKg(newPrice, newUnit, bagWt));
                harvest.setQuantityKg(toQuantityKg(newQty, newUnit, bagWt));
            }

            harvestService.updateHarvest(harvest);

            String message = "Harvest updated: " + harvest.getCropName() + " - " +
                    harvest.getQuantity().stripTrailingZeros().toPlainString() + " " + harvest.getUnit() +
                    " @ KES " + harvest.getPricePerUnit().stripTrailingZeros().toPlainString() + "/unit";
            notificationService.sendSms(msisdn, message);

            sessionStore.end(sessionId);
            return "END Harvest updated successfully!\n\n" +
                    harvest.getCropName() + ": " +
                    harvest.getQuantity().stripTrailingZeros().toPlainString() + " " + harvest.getUnit() +
                    " @ KES " + harvest.getPricePerUnit().stripTrailingZeros().toPlainString() + "/unit";

        } catch (Exception ex) {
            log.error("Failed to update harvest", ex);
            sessionStore.end(sessionId);
            return "END Failed to update harvest. Please try again.";
        }
    }

    // ── REMOVE HARVEST flow ──────────────────────────────────────────

    private String removeHarvestStep(String sessionId, Session session, String msisdn, String last) {
        if (session.step == 1) {
            if ("1".equals(last)) {
                try {
                    String harvestIdStr = session.data.get("selectedHarvestId");
                    if (harvestIdStr == null) {
                        session.reset();
                        return "END Session expired. Please start again.";
                    }

                    Long harvestId = Long.parseLong(harvestIdStr);
                    var harvestOpt = harvestService.getHarvestByIdWithFarmer(harvestId);
                    if (harvestOpt.isEmpty()) {
                        session.reset();
                        return "END Harvest no longer exists.";
                    }
                    Harvest harvest = harvestOpt.get();

                    Farmer farmer = harvest.getFarmer();
                    String farmerName = farmer.getName();
                    String farmerPhone = farmer.getPhoneNumber();
                    String cropName = harvest.getCropName();
                    String qty = harvest.getQuantity().stripTrailingZeros().toPlainString();
                    String unit = harvest.getUnit();
                    String price = harvest.getPricePerUnit().stripTrailingZeros().toPlainString();
                    String county = harvest.getCounty();

                    harvestService.updateHarvestStatus(harvestId, HarvestStatus.EXPIRED);

                    // Send SMS to farmer
                    try {
                        notificationService.sendSms(msisdn,
                                "Removal request for " + cropName +
                                        " submitted. Admin will process it shortly.");
                    } catch (Exception e) {
                        log.warn("Failed to send SMS to farmer: {}", e.getMessage());
                    }

                    // Send SMS to admin
                    try {
                        notificationService.sendSms("+254700000000",
                                "REMOVAL REQUEST:\n" +
                                        "Farmer: " + farmerName +
                                        " (" + farmerPhone + ")\n" +
                                        "Crop: " + cropName + " - " +
                                        qty + " " + unit + "\n" +
                                        "Price: KES " + price +
                                        "/" + unit + "\nCounty: " + county + "\n" +
                                        "ACTION REQUIRED: Review and remove from marketplace.");
                    } catch (Exception e) {
                        log.warn("Failed to send SMS to admin: {}", e.getMessage());
                    }

                    sessionStore.end(sessionId);
                    return "END Removal request submitted!\nAdmin has been notified.\n" +
                            cropName + " will be removed from the marketplace.\n" +
                            "You will receive SMS confirmation.";

                } catch (Exception ex) {
                    log.error("Failed to process removal request", ex);
                    sessionStore.end(sessionId);
                    return "END Failed to process request. Please try again.";
                }
            } else if ("2".equals(last) || "0".equals(last)) {
                session.flow = "MY_HARVESTS";
                session.step = 2;
                return buildHarvestDetailScreen(session);
            } else if ("00".equals(last)) {
                session.reset();
                return MAIN_MENU;
            } else {
                String cropName = session.data.getOrDefault("selectedHarvestCrop", "this harvest");
                return "CON Confirm removal request for " + cropName + ":\n\n" +
                        "1. Confirm Request\n" +
                        "2. Cancel\n" +
                        "0. Back\n" +
                        "00. Main Menu";
            }
        }

        session.reset();
        return MAIN_MENU;
    }

    // ── immediate responses ──────────────────────────────────────────

    private String profileResponse(String msisdn) {
        return farmerService.getFarmerByPhone(msisdn).map(f -> String.format(
                "END Name: %s\nPhone: %s\nCounty: %s\nLocation: %s\nStatus: %s",
                f.getName(), f.getPhoneNumber(), f.getCounty(), f.getLocation(), f.getStatus()))
                .orElse("END Not registered. Dial *384# and select 1.");
    }
    
    private String marketPricesResponse() {
        var prices = marketPriceService.getAllPrices();
        if (prices.isEmpty())
            return "END No market prices at the moment.";
        StringBuilder sb = new StringBuilder("END Market Prices:");
        prices.stream().limit(5).forEach(p -> sb.append("\n")
                .append(truncate(p.getCropName(), 12)).append(": KES ")
                .append(p.getPricePerKg()).append("/").append(p.getUnit()));
        return sb.toString();
    }

    private String helpResponse() {
        return "END KilimoChain Help:\n" +
                "1. Register your profile\n" +
                "2. View your profile\n" +
                "3. List a harvest\n" +
                "4. View & manage harvests\n" +
                "5. See market prices\n\n" +
                "Dial *384# to start.\n" +
                "0 = go back  00 = main menu";
    }

    // ── prompt builder ────────────────────────────────────────────────

    private String prompt(Session session) {
        String lang = session.data.getOrDefault("language", "EN");
        String text;

        if ("SW".equals(lang)) {
            text = switch (session.flow + "_" + session.step) {
                case "REGISTER_1" -> "Ingiza Jina Lako:\n(herufi tu, mf. John Mwangi)";
                case "REGISTER_2" -> "Ingiza Kaunti:\n(mf. Nakuru, Kisumu, Meru)";
                case "REGISTER_3" -> "Ingiza Mahali:\n(mf. Rongai Town)";
                case "REGISTER_4" -> "Ingiza Namba ya Kitambulisho:\n(mf. 12345678)";
                case "HARVEST_1" -> "Ingiza Jina la Zao:\n(mf. Mahindi, Nyanya,\nMvua, Sukuma Wiki)";
                case "HARVEST_2" -> "Ingiza Kiasi:\n(nambari tu, mf. 110)";
                case "HARVEST_3" -> "Chagua Kipimo:\n1. KG\n2. MAGUNIA\n3. TANI";
                case "HARVEST_4" -> "Ingiza Uzani wa Gunia (KG):\n(mf. 90 kwa gunia 90kg)";
                case "HARVEST_5" -> "Ingiza Bei Kwa Kipimo (KES):\n(bei kwa gunia/kg/tani)";
                case "HARVEST_6" -> "Kagua muhtasari hapo juu.";
                default -> "Chagua chaguo:";
            };
        } else {
            text = switch (session.flow + "_" + session.step) {
                case "REGISTER_1" -> "Enter Full Name:\n(letters only, e.g. John Mwangi)";
                case "REGISTER_2" -> "Enter County:\n(e.g. Nakuru, Kisumu, Meru)";
                case "REGISTER_3" -> "Enter Location:\n(e.g. Rongai Town)";
                case "REGISTER_4" -> "Enter ID Number:\n(e.g. 12345678)";
                case "HARVEST_1" -> "Enter Crop Name:\n(e.g. Maize, Tomatoes,\nAvocado, Sukuma Wiki)";
                case "HARVEST_2" -> "Enter Quantity:\n(numbers only, e.g. 110)";
                case "HARVEST_3" -> "Select Unit:\n1. KG\n2. BAGS\n3. TONS";
                case "HARVEST_4" -> "Enter bag weight in KG:\n(e.g. 90 for 90kg bag)";
                case "HARVEST_5" -> "Enter Price Per Unit (KES):\n(price per bag/kg/ton)";
                case "HARVEST_6" -> "Review summary above.";
                default -> "Select an option:";
            };
        }

        String backLabel = "SW".equals(lang) ? "Nyuma" : "Back";
        String menuLabel = "SW".equals(lang) ? "Menyu" : "Menu";
        return "CON " + text + "\n\n0. " + backLabel + "\n00. " + menuLabel;
    }

    private String error(String message, Session session) {
        String lang = session.data.getOrDefault("language", "EN");
        String text;

        if ("SW".equals(lang)) {
            text = switch (session.flow + "_" + session.step) {
                case "REGISTER_1" -> "Ingiza Jina Lako:";
                case "REGISTER_2" -> "Ingiza Kaunti:";
                case "REGISTER_3" -> "Ingiza Mahali:";
                case "REGISTER_4" -> "Ingiza Namba ya Kitambulisho:";
                case "HARVEST_1" -> "Ingiza Jina la Zao:";
                case "HARVEST_2" -> "Ingiza Kiasi:";
                case "HARVEST_3" -> "Chagua Kipimo (1.KG 2.MAGUNIA 3.TANI):";
                case "HARVEST_4" -> "Ingiza Uzani wa Gunia (KG):";
                case "HARVEST_5" -> "Ingiza Bei Kwa Kipimo (KES):";
                case "HARVEST_6" -> "Ingiza 1 kukubali:";
                default -> "Jaribu tena:";
            };
        } else {
            text = switch (session.flow + "_" + session.step) {
                case "REGISTER_1" -> "Enter Full Name:";
                case "REGISTER_2" -> "Enter County:";
                case "REGISTER_3" -> "Enter Location:";
                case "REGISTER_4" -> "Enter ID Number:";
                case "HARVEST_1" -> "Enter Crop Name:";
                case "HARVEST_2" -> "Enter Quantity:";
                case "HARVEST_3" -> "Select Unit (1.KG 2.BAGS 3.TONS):";
                case "HARVEST_4" -> "Enter bag weight in KG:";
                case "HARVEST_5" -> "Enter Price Per Unit (KES):";
                case "HARVEST_6" -> "Enter 1 to confirm:";
                default -> "Try again:";
            };
        }

        String backLabel = "SW".equals(lang) ? "Nyuma" : "Back";
        String menuLabel = "SW".equals(lang) ? "Menyu" : "Menu";
        return "CON " + message + "\n\n" + text + "\n\n0. " + backLabel + "\n00. " + menuLabel;
    }

    private String dataKey(String flow, int step) {
        return flow + "_" + step;
    }

    private BigDecimal bagWeight(Session session, String unit) {
        return switch (unit.toUpperCase()) {
            case "BAGS" -> session.data.containsKey("bagWeight")
                    ? new BigDecimal(session.data.get("bagWeight"))
                    : BigDecimal.valueOf(90);
            case "TONS" -> BigDecimal.valueOf(1000);
            default -> BigDecimal.ONE;
        };
    }

    private String harvestConfirmation(Session session) {
        String crop = session.data.get(dataKey("HARVEST", 1));
        BigDecimal qty = new BigDecimal(session.data.get(dataKey("HARVEST", 2)));
        String unit = session.data.get(dataKey("HARVEST", 3));
        BigDecimal price = new BigDecimal(session.data.getOrDefault(dataKey("HARVEST", 5), "0"));
        BigDecimal bagWt = bagWeight(session, unit);

        BigDecimal qtyKg = toQuantityKg(qty, unit, bagWt);
        BigDecimal qtyTons = qtyKg.divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal bags = "BAGS".equals(unit) ? qty
                : qtyKg.divide(bagWt, 0, java.math.RoundingMode.HALF_UP);
        BigDecimal priceKg = toPricePerKg(price, unit, bagWt);

        String unitLabel = "BAGS".equals(unit)
                ? "BAGS (" + bagWt.stripTrailingZeros().toPlainString() + "kg ea)"
                : unit;

        return "CON " + crop + ": " + qty.stripTrailingZeros().toPlainString() + " " + unitLabel + "\n" +
                "= " + qtyKg.stripTrailingZeros().toPlainString() + " KG" +
                " / " + qtyTons.toPlainString() + " Tonnes" +
                (!"BAGS".equals(unit)
                        ? "\n= " + bags.toPlainString() + " bags (" + bagWt.stripTrailingZeros().toPlainString()
                                + "kg ea)"
                        : "")
                + "\n" +
                "@ KES " + price.stripTrailingZeros().toPlainString() + "/" + unit + "\n" +
                "= KES " + priceKg.toPlainString() + "/KG\n\n" +
                "1. Confirm & Save\n0. Back\n00. Main Menu";
    }

    private BigDecimal toPricePerKg(BigDecimal pricePerUnit, String unit, BigDecimal bagWeightKg) {
        return switch (unit.toUpperCase()) {
            case "BAGS" -> pricePerUnit.divide(bagWeightKg, 2, java.math.RoundingMode.HALF_UP);
            case "TONS" -> pricePerUnit.divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP);
            default -> pricePerUnit;
        };
    }

    private BigDecimal toQuantityKg(BigDecimal quantity, String unit, BigDecimal bagWeightKg) {
        return switch (unit.toUpperCase()) {
            case "BAGS" -> quantity.multiply(bagWeightKg);
            case "TONS" -> quantity.multiply(BigDecimal.valueOf(1000));
            default -> quantity;
        };
    }

    private BigDecimal deriveEffectiveBagWeight(Harvest harvest) {
        return switch (harvest.getUnit().toUpperCase()) {
            case "KG" -> BigDecimal.ONE;
            case "TONS" -> BigDecimal.valueOf(1000);
            default -> {
                if (harvest.getQuantityKg() != null && harvest.getQuantity().compareTo(BigDecimal.ZERO) != 0)
                    yield harvest.getQuantityKg().divide(harvest.getQuantity(), 2, java.math.RoundingMode.HALF_UP);
                yield BigDecimal.valueOf(90);
            }
        };
    }

    // ── validators ────────────────────────────────────────────────────

    private String validateName(String v, String lang) {
        v = v.trim();
        if (v.isEmpty())
            return "SW".equals(lang) ? "Jina haliwezi kuwa tupu." : "Name cannot be empty.";
        if (v.length() < 2)
            return "SW".equals(lang) ? "Jina ni fupi sana (min 2 herufi)." : "Name is too short (min 2 chars).";
        if (v.length() > 50)
            return "SW".equals(lang) ? "Jina ni ndefu sana (max 50 herufi)." : "Name is too long (max 50 chars).";
        if (!v.matches("[a-zA-Z ]+"))
            return "SW".equals(lang) ? "Jina lazima liwe na herufi tu." : "Name must contain letters only.";
        return null;
    }

    private String validateName(String v) {
        return validateName(v, "EN");
    }

    private String validateCounty(String v, String lang) {
        v = v.trim();
        if (v.isEmpty())
            return "SW".equals(lang) ? "Kaunti haiwezi kuwa tupu." : "County cannot be empty.";
        if (!KENYAN_COUNTIES.contains(v.toLowerCase()))
            return "SW".equals(lang)
                ? "Kaunti si sahihi. Ingiza kaunti\nhalali ya Kenya."
                : "Invalid county. Enter a valid\nKenyan county name.";
        return null;
    }

    private String validateCounty(String v) {
        return validateCounty(v, "EN");
    }

    private String validateLocation(String v, String lang) {
        v = v.trim();
        if (v.isEmpty())
            return "SW".equals(lang) ? "Mahali haiwezi kuwa tupu." : "Location cannot be empty.";
        if (v.length() < 2)
            return "SW".equals(lang) ? "Mahali ni fupi sana (min 2 herufi)." : "Location is too short (min 2 chars).";
        if (v.length() > 100)
            return "SW".equals(lang) ? "Mahali ni ndefu sana (max 100 herufi)." : "Location is too long (max 100 chars).";
        return null;
    }

    private String validateLocation(String v) {
        return validateLocation(v, "EN");
    }

    private String validateIdNumber(String v, String lang) {
        v = v.trim();
        if (v.isEmpty())
            return "SW".equals(lang) ? "Namba ya ID haiwezi kuwa tupu." : "ID number cannot be empty.";
        if (v.length() < 5)
            return "SW".equals(lang) ? "ID ni fupi sana (min 5 herufi)." : "ID number is too short (min 5 chars).";
        if (v.length() > 20)
            return "SW".equals(lang) ? "ID ni ndefu sana (max 20 herufi)." : "ID number is too long (max 20 chars).";
        return null;
    }

    private String validateIdNumber(String v) {
        return validateIdNumber(v, "EN");
    }

    private String validateCropName(String v) {
        v = v.trim();
        if (v.isEmpty())
            return "Crop name cannot be empty.";
        if (v.length() < 2)
            return "Name too short (min 2 chars).";
        if (v.length() > 60)
            return "Name too long (max 60 chars).";
        if (!v.matches(".*[a-zA-Z].*"))
            return "Name must include at least one letter.";
        return null;
    }

    private String cleanNumeric(String v) {
        if (v == null)
            return "";
        String s = v.trim()
                .replaceAll(",", "")
                .replaceAll("(?i)(kes|ksh|sh\\.?)", "")
                .replaceAll("(?i)(/bag[s]?|/kg[s]?|/ton[s]?|bags?|kg[s]?|ton[s]?)", "")
                .replaceAll("\\s+", "")
                .trim();
        s = s.replaceAll("[^0-9.]", "");
        int dot = s.indexOf('.');
        if (dot >= 0)
            s = s.substring(0, dot + 1) + s.substring(dot + 1).replace(".", "");
        return s;
    }

    private String validateQuantity(String v) {
        try {
            double qty = Double.parseDouble(v);
            if (qty <= 0)
                return "Quantity must be greater than 0.";
            if (qty > 999_999)
                return "Quantity is too large.";
            return null;
        } catch (NumberFormatException e) {
            return "Enter a number (e.g. 110).";
        }
    }

    private String normalizeUnit(String v) {
        String s = v == null ? "" : v.trim();
        return switch (s) {
            case "1" -> "KG";
            case "2" -> "BAGS";
            case "3" -> "TONS";
            default -> {
                String upper = s.toUpperCase().replaceAll("[^A-Z]", "");
                yield switch (upper) {
                    case "KG", "KGS", "KILOGRAM", "KILOGRAMS" -> "KG";
                    case "BAG", "BAGS", "SACK", "SACKS", "GUNIA", "GUNIAS" -> "BAGS";
                    case "TON", "TONS", "TONNE", "TONNES", "MT" -> "TONS";
                    default -> s.trim().toUpperCase();
                };
            }
        };
    }

    private String validateUnit(String v) {
        if (!VALID_UNITS.contains(v.trim().toUpperCase()))
            return "Invalid unit.\nEnter: 1.KG  2.BAGS  3.TONS";
        return null;
    }

    private String validateBagWeight(String v) {
        try {
            double w = Double.parseDouble(v);
            if (w <= 0)
                return "Bag weight must be greater than 0.";
            if (w > 1000)
                return "Bag weight too large (max 1000 kg).";
            return null;
        } catch (NumberFormatException e) {
            return "Enter a number (e.g. 90 for 90kg bag).";
        }
    }

    private String validatePrice(String v) {
        try {
            double price = Double.parseDouble(v);
            if (price <= 0)
                return "Price must be greater than 0.";
            if (price > 999_999)
                return "Price is too large.";
            return null;
        } catch (NumberFormatException e) {
            return "Enter a number (e.g. 7000).";
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }

    // ── log ──────────────────────────────────────────────────────────

    private void saveUssdLog(String phone, String content, SmsDirection direction, SmsStatus status) {
        SmsLog entry = new SmsLog();
        entry.setPhoneNumber(phone);
        entry.setMessageContent(content != null ? content : "");
        entry.setDirection(direction);
        entry.setStatus(status);
        smsLogRepository.save(entry);
    }
}