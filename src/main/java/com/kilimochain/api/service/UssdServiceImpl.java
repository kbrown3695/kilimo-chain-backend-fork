package com.kilimochain.api.service;

import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.entity.SmsLog.SmsDirection;
import com.kilimochain.api.entity.SmsLog.SmsStatus;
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

    private final FarmerService      farmerService;
    private final HarvestService     harvestService;
    private final MarketPriceService marketPriceService;
    private final SmsLogRepository   smsLogRepository;
    private final SmsRateLimiter     smsRateLimiter;
    private final UssdSessionStore   sessionStore;

    // ── menus ────────────────────────────────────────────────────────

    private static final String MAIN_MENU =
        "CON Welcome to Kilimo-Chain\n\n" +
        "1. Register\n" +
        "2. My Profile\n" +
        "3. Add Harvest\n" +
        "4. My Harvests\n" +
        "5. Market Prices\n" +
        "6. Help";

    // ── validation constants ─────────────────────────────────────────

    private static final Set<String> KENYAN_COUNTIES = Set.of(
        "nairobi","mombasa","kwale","kilifi","tana river","lamu","taita taveta",
        "garissa","wajir","mandera","marsabit","isiolo","meru","tharaka nithi",
        "embu","kitui","machakos","makueni","nyandarua","nyeri","kirinyaga",
        "murang'a","kiambu","turkana","west pokot","samburu","trans nzoia",
        "uasin gishu","elgeyo marakwet","nandi","baringo","laikipia","nakuru",
        "narok","kajiado","kericho","bomet","kakamega","vihiga","bungoma",
        "busia","siaya","kisumu","homa bay","migori","kisii","nyamira"
    );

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
            // Only the last segment is what the user just typed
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

        // No active flow — user is at main menu
        if (session.flow.isEmpty()) {
            return handleMainMenu(session, msisdn, last);
        }

        // "00" = jump straight to main menu from anywhere
        if ("00".equals(last)) {
            session.reset();
            return MAIN_MENU;
        }

        // "0" at any point = go back one step (or main menu if at step 1)
        if ("0".equals(last)) {
            return goBack(sessionId, session);
        }

        return switch (session.flow) {
            case "REGISTER" -> registerStep(sessionId, session, msisdn, last);
            case "HARVEST"  -> harvestStep(sessionId, session, msisdn, last);
            default -> { session.reset(); yield MAIN_MENU; }
        };
    }

    private String handleMainMenu(Session session, String msisdn, String input) {
        return switch (input) {
            case "1" -> { session.flow = "REGISTER"; session.step = 1; yield prompt(session); }
            case "2" -> profileResponse(msisdn);
            case "3" -> {
                var farmerOpt = farmerService.getFarmerByPhone(msisdn);
                if (farmerOpt.isEmpty()) yield "END Please register first (option 1).";
                session.flow = "HARVEST"; session.step = 1; yield prompt(session);
            }
            case "4" -> myHarvestsResponse(msisdn);
            case "5" -> marketPricesResponse();
            case "6" -> helpResponse();
            default  -> "CON Invalid option.\n\n" + MAIN_MENU.replace("CON ", "");
        };
    }

    // ── back navigation ───────────────────────────────────────────────

    private String goBack(String sessionId, Session session) {
        if (session.step <= 1) {
            session.reset();
            return MAIN_MENU;
        }
        session.step--;
        // HARVEST: if going back from price (step 5) and unit isn't BAGS, skip step 4
        if ("HARVEST".equals(session.flow) && session.step == 4) {
            String unit = session.data.get(dataKey("HARVEST", 3));
            if (unit == null || !"BAGS".equals(unit)) {
                session.step = 3;
            }
        }
        session.data.remove(dataKey(session.flow, session.step));
        if ("HARVEST".equals(session.flow) && session.step <= 3) {
            session.data.remove("bagWeight");
        }
        // Confirmation step uses a custom screen; all other steps use prompt()
        if ("HARVEST".equals(session.flow) && session.step == 6) {
            return harvestConfirmation(session);
        }
        return prompt(session);
    }

    // ── REGISTER flow ────────────────────────────────────────────────

    private String registerStep(String sessionId, Session session, String msisdn, String last) {
        return switch (session.step) {

            case 1 -> {
                String err = validateName(last);
                if (err != null) yield error(err, session);
                session.data.put(dataKey(session.flow, 1), last);
                session.step = 2;
                yield prompt(session);
            }

            case 2 -> {
                String err = validateCounty(last);
                if (err != null) yield error(err, session);
                session.data.put(dataKey(session.flow, 2), last.trim());
                session.step = 3;
                yield prompt(session);
            }

            case 3 -> {
                String err = validateLocation(last);
                if (err != null) yield error(err, session);
                if (farmerService.getFarmerByPhone(msisdn).isPresent()) {
                    sessionStore.end(sessionId);
                    yield "END You are already registered on KilimoChain.";
                }
                Farmer farmer = new Farmer();
                farmer.setName(session.data.get(dataKey("REGISTER", 1)));
                farmer.setCounty(session.data.get(dataKey("REGISTER", 2)));
                farmer.setLocation(last.trim());
                farmer.setPhoneNumber(msisdn);
                try {
                    farmerService.registerFarmer(farmer);
                    sessionStore.end(sessionId);
                    yield "END Registration successful!\nWelcome, " + farmer.getName() + ".";
                } catch (RuntimeException ex) {
                    sessionStore.end(sessionId);
                    yield "END " + ex.getMessage();
                } catch (Exception ex) {
                    sessionStore.end(sessionId);
                    yield "END Registration failed. Please try again.";
                }
            }

            default -> { session.reset(); yield MAIN_MENU; }
        };
    }

    // ── HARVEST flow ─────────────────────────────────────────────────

    private String harvestStep(String sessionId, Session session, String msisdn, String last) {
        return switch (session.step) {

            case 1 -> {
                String err = validateCropName(last);
                if (err != null) yield error(err, session);
                session.data.put(dataKey(session.flow, 1), last.trim());
                session.step = 2;
                yield prompt(session);
            }

            case 2 -> {
                String qty = cleanNumeric(last);
                String err = validateQuantity(qty);
                if (err != null) yield error(err, session);
                session.data.put(dataKey(session.flow, 2), qty);
                session.step = 3;
                yield prompt(session);
            }

            case 3 -> {
                String normalized = normalizeUnit(last);
                String err = validateUnit(normalized);
                if (err != null) yield error(err, session);
                session.data.put(dataKey(session.flow, 3), normalized);
                // BAGS needs an extra step to capture the weight per bag
                session.step = "BAGS".equals(normalized) ? 4 : 5;
                yield prompt(session);
            }

            case 4 -> {
                // Bag-weight step — only reached when unit = BAGS
                String wt  = cleanNumeric(last);
                String err = validateBagWeight(wt);
                if (err != null) yield error(err, session);
                session.data.put("bagWeight", wt);
                session.step = 5;
                yield prompt(session);
            }

            case 5 -> {
                // Price — clean, validate, store, show confirmation
                String price = cleanNumeric(last);
                String err   = validatePrice(price);
                if (err != null) yield error(err, session);
                session.data.put(dataKey(session.flow, 5), price);
                session.step = 6;
                yield harvestConfirmation(session);
            }

            case 6 -> {
                // Confirmation — "1" saves, anything else re-shows summary
                if (!"1".equals(last)) yield harvestConfirmation(session);
                var farmerOpt = farmerService.getFarmerByPhone(msisdn);
                if (farmerOpt.isEmpty()) {
                    sessionStore.end(sessionId);
                    yield "END Please register first (dial *384# → option 1).";
                }
                try {
                    String unitVal   = session.data.get(dataKey("HARVEST", 3));
                    BigDecimal qty   = new BigDecimal(session.data.get(dataKey("HARVEST", 2)));
                    BigDecimal price = new BigDecimal(session.data.get(dataKey("HARVEST", 5)));
                    BigDecimal bagWt = bagWeight(session, unitVal);
                    Harvest harvest  = new Harvest();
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

            default -> { session.reset(); yield MAIN_MENU; }
        };
    }

    // ── immediate responses ──────────────────────────────────────────

    private String profileResponse(String msisdn) {
        return farmerService.getFarmerByPhone(msisdn).map(f ->
            String.format(
                "END Name: %s\nPhone: %s\nCounty: %s\nLocation: %s\nStatus: %s",
                f.getName(), f.getPhoneNumber(), f.getCounty(), f.getLocation(), f.getStatus()
            )
        ).orElse("END Not registered. Dial *384# and select 1.");
    }

    private String myHarvestsResponse(String msisdn) {
        var farmerOpt = farmerService.getFarmerByPhone(msisdn);
        if (farmerOpt.isEmpty()) return "END Please register first (option 1).";
        var harvests = harvestService.getHarvestsByFarmer(farmerOpt.get().getId());
        if (harvests.isEmpty()) return "END No harvests yet. Select 3 to add one.";
        StringBuilder sb = new StringBuilder("END Your Harvests:");
        harvests.forEach(h -> sb.append("\n")
            .append(h.getCropName()).append(": ")
            .append(h.getQuantity()).append(" ").append(h.getUnit())
            .append(" @ KES ").append(h.getPricePerUnit()));
        return sb.toString();
    }

    private String marketPricesResponse() {
        var prices = marketPriceService.getAllPrices();
        if (prices.isEmpty()) return "END No market prices at the moment.";
        StringBuilder sb = new StringBuilder("END Market Prices:");
        prices.stream().limit(6).forEach(p -> sb.append("\n")
            .append(p.getCropName()).append(": KES ")
            .append(p.getPricePerKg()).append("/").append(p.getUnit()));
        return sb.toString();
    }

    private String helpResponse() {
        return "END KilimoChain Help:\n" +
               "1. Register your profile\n" +
               "2. View your profile\n" +
               "3. List a harvest\n" +
               "4. View your harvests\n" +
               "5. See market prices\n\n" +
               "Dial *384# to start.\n" +
               "0 = go back  00 = main menu";
    }

    // ── prompt builder ────────────────────────────────────────────────

    private String prompt(Session session) {
        String text = switch (session.flow + "_" + session.step) {
            case "REGISTER_1" -> "Enter Full Name:\n(letters only, e.g. John Mwangi)";
            case "REGISTER_2" -> "Enter County:\n(e.g. Nakuru, Kisumu, Meru)";
            case "REGISTER_3" -> "Enter Location:\n(e.g. Rongai Town)";
            case "HARVEST_1"  -> "Enter Crop Name:\n(e.g. Maize, Tomatoes,\nAvocado, Sukuma Wiki)";
            case "HARVEST_2"  -> "Enter Quantity:\n(numbers only, e.g. 110)";
            case "HARVEST_3"  -> "Select Unit:\n1. KG\n2. BAGS\n3. TONS";
            case "HARVEST_4"  -> "Enter bag weight in KG:\n(e.g. 90 for 90kg bag)";
            case "HARVEST_5"  -> "Enter Price Per Unit (KES):\n(price per bag/kg/ton)";
            case "HARVEST_6"  -> "Review summary above.";
            default           -> "Select an option:";
        };
        return "CON " + text + "\n\n0. Back\n00. Main Menu";
    }

    private String error(String message, Session session) {
        String text = switch (session.flow + "_" + session.step) {
            case "REGISTER_1" -> "Enter Full Name:";
            case "REGISTER_2" -> "Enter County:";
            case "REGISTER_3" -> "Enter Location:";
            case "HARVEST_1"  -> "Enter Crop Name:";
            case "HARVEST_2"  -> "Enter Quantity:";
            case "HARVEST_3"  -> "Select Unit (1.KG 2.BAGS 3.TONS):";
            case "HARVEST_4"  -> "Enter bag weight in KG:";
            case "HARVEST_5"  -> "Enter Price Per Unit (KES):";
            case "HARVEST_6"  -> "Enter 1 to confirm:";
            default           -> "Try again:";
        };
        return "CON " + message + "\n\n" + text + "\n\n0. Back\n00. Main Menu";
    }

    private String dataKey(String flow, int step) {
        return flow + "_" + step;
    }

    /** Returns the effective kg weight of one unit for a HARVEST session. */
    private BigDecimal bagWeight(Session session, String unit) {
        return switch (unit.toUpperCase()) {
            case "BAGS" -> session.data.containsKey("bagWeight")
                           ? new BigDecimal(session.data.get("bagWeight"))
                           : BigDecimal.valueOf(90);
            case "TONS" -> BigDecimal.valueOf(1000);
            default     -> BigDecimal.ONE; // KG
        };
    }

    /** Builds the conversion-summary confirmation screen shown before saving. */
    private String harvestConfirmation(Session session) {
        String      crop  = session.data.get(dataKey("HARVEST", 1));
        BigDecimal  qty   = new BigDecimal(session.data.get(dataKey("HARVEST", 2)));
        String      unit  = session.data.get(dataKey("HARVEST", 3));
        BigDecimal  price = new BigDecimal(session.data.getOrDefault(dataKey("HARVEST", 5), "0"));
        BigDecimal  bagWt = bagWeight(session, unit);

        BigDecimal qtyKg   = toQuantityKg(qty, unit, bagWt);
        BigDecimal qtyTons = qtyKg.divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal bags    = "BAGS".equals(unit) ? qty
                             : qtyKg.divide(bagWt, 0, java.math.RoundingMode.HALF_UP);
        BigDecimal priceKg = toPricePerKg(price, unit, bagWt);

        String unitLabel = "BAGS".equals(unit)
            ? "BAGS (" + bagWt.stripTrailingZeros().toPlainString() + "kg ea)"
            : unit;

        return "CON " + crop + ": " + qty.stripTrailingZeros().toPlainString() + " " + unitLabel + "\n" +
               "= " + qtyKg.stripTrailingZeros().toPlainString() + " KG" +
               " / " + qtyTons.toPlainString() + " Tonnes" +
               (!"BAGS".equals(unit)
                   ? "\n= " + bags.toPlainString() + " bags (" + bagWt.stripTrailingZeros().toPlainString() + "kg ea)"
                   : "") + "\n" +
               "@ KES " + price.stripTrailingZeros().toPlainString() + "/" + unit + "\n" +
               "= KES " + priceKg.toPlainString() + "/KG\n\n" +
               "1. Confirm & Save\n0. Back\n00. Main Menu";
    }

    /** Normalize to price-per-kg for market comparison. bagWeightKg is used when unit=BAGS. */
    private BigDecimal toPricePerKg(BigDecimal pricePerUnit, String unit, BigDecimal bagWeightKg) {
        return switch (unit.toUpperCase()) {
            case "BAGS" -> pricePerUnit.divide(bagWeightKg, 2, java.math.RoundingMode.HALF_UP);
            case "TONS" -> pricePerUnit.divide(BigDecimal.valueOf(1000), 2, java.math.RoundingMode.HALF_UP);
            default     -> pricePerUnit;
        };
    }

    /** Normalize quantity to kilograms. bagWeightKg is used when unit=BAGS. */
    private BigDecimal toQuantityKg(BigDecimal quantity, String unit, BigDecimal bagWeightKg) {
        return switch (unit.toUpperCase()) {
            case "BAGS" -> quantity.multiply(bagWeightKg);
            case "TONS" -> quantity.multiply(BigDecimal.valueOf(1000));
            default     -> quantity;
        };
    }

    // ── validators ────────────────────────────────────────────────────

    private String validateName(String v) {
        v = v.trim();
        if (v.isEmpty())               return "Name cannot be empty.";
        if (v.length() < 2)            return "Name is too short (min 2 chars).";
        if (v.length() > 50)           return "Name is too long (max 50 chars).";
        if (!v.matches("[a-zA-Z ]+"))  return "Name must contain letters only.";
        return null;
    }

    private String validateCounty(String v) {
        v = v.trim();
        if (v.isEmpty()) return "County cannot be empty.";
        if (!KENYAN_COUNTIES.contains(v.toLowerCase()))
            return "Invalid county. Enter a valid\nKenyan county name.";
        return null;
    }

    private String validateLocation(String v) {
        v = v.trim();
        if (v.isEmpty())     return "Location cannot be empty.";
        if (v.length() < 2)  return "Location is too short (min 2 chars).";
        if (v.length() > 100) return "Location is too long (max 100 chars).";
        return null;
    }

    private String validateCropName(String v) {
        v = v.trim();
        if (v.isEmpty())                     return "Crop name cannot be empty.";
        if (v.length() < 2)                  return "Name too short (min 2 chars).";
        if (v.length() > 60)                 return "Name too long (max 60 chars).";
        // Must contain at least one letter — rejects pure numbers or special-char strings
        if (!v.matches(".*[a-zA-Z].*"))      return "Name must include at least one letter.";
        return null;
    }

    /**
     * Strips currency labels, unit suffixes, commas and spaces from a numeric input so
     * farmers can type naturally — "7000/bag", "KES 7,000", "90kg", "1 500" all become
     * the plain number the system needs.
     */
    private String cleanNumeric(String v) {
        if (v == null) return "";
        String s = v.trim()
            // remove commas used as thousands separators
            .replaceAll(",", "")
            // remove currency prefixes / suffixes (case-insensitive)
            .replaceAll("(?i)(kes|ksh|sh\\.?)", "")
            // remove unit suffixes that may follow the number
            .replaceAll("(?i)(/bag[s]?|/kg[s]?|/ton[s]?|bags?|kg[s]?|ton[s]?)", "")
            .replaceAll("\\s+", "")
            .trim();
        // keep only the numeric portion (digits + at most one decimal point)
        s = s.replaceAll("[^0-9.]", "");
        int dot = s.indexOf('.');
        if (dot >= 0) s = s.substring(0, dot + 1) + s.substring(dot + 1).replace(".", "");
        return s;
    }

    private String validateQuantity(String v) {
        try {
            double qty = Double.parseDouble(v);
            if (qty <= 0)       return "Quantity must be greater than 0.";
            if (qty > 999_999)  return "Quantity is too large.";
            return null;
        } catch (NumberFormatException e) {
            return "Enter a number (e.g. 110).";
        }
    }

    /** Maps natural-language unit variants (and menu numbers 1/2/3) to canonical KG/BAGS/TONS. */
    private String normalizeUnit(String v) {
        String s = v == null ? "" : v.trim();
        return switch (s) {
            case "1" -> "KG";
            case "2" -> "BAGS";
            case "3" -> "TONS";
            default  -> {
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
            if (w <= 0)    return "Bag weight must be greater than 0.";
            if (w > 1000)  return "Bag weight too large (max 1000 kg).";
            return null;
        } catch (NumberFormatException e) {
            return "Enter a number (e.g. 90 for 90kg bag).";
        }
    }

    private String validatePrice(String v) {
        try {
            double price = Double.parseDouble(v);
            if (price <= 0)      return "Price must be greater than 0.";
            if (price > 999_999) return "Price is too large.";
            return null;
        } catch (NumberFormatException e) {
            return "Enter a number (e.g. 7000).";
        }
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
