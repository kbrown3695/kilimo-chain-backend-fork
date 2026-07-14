package com.kilimochain.api.util;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.kilimochain.api.entity.*;
import com.kilimochain.api.enums.*;
import com.kilimochain.api.repository.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;

@Component
public class DataSeeder implements CommandLineRunner {

  private final FarmerRepository farmerRepository;
  private final BuyerRepository buyerRepository;
  private final AdminRepository adminRepository;
  private final HarvestRepository harvestRepository;
  private final BuyerRequestRepository buyerRequestRepository;
  private final TransactionRepository transactionRepository;
  private final MarketPriceRepository marketPriceRepository;
  private final SmsLogRepository smsLogRepository;
  private final NotificationRepository notificationRepository;
  private final PasswordEncoder passwordEncoder;

  public DataSeeder(
      FarmerRepository farmerRepository,
      BuyerRepository buyerRepository,
      AdminRepository adminRepository,
      HarvestRepository harvestRepository,
      BuyerRequestRepository buyerRequestRepository,
      TransactionRepository transactionRepository,
      MarketPriceRepository marketPriceRepository,
      SmsLogRepository smsLogRepository,
      NotificationRepository notificationRepository,
      PasswordEncoder passwordEncoder
  ) {
    this.farmerRepository = farmerRepository;
    this.buyerRepository = buyerRepository;
    this.adminRepository = adminRepository;
    this.harvestRepository = harvestRepository;
    this.buyerRequestRepository = buyerRequestRepository;
    this.transactionRepository = transactionRepository;
    this.marketPriceRepository = marketPriceRepository;
    this.smsLogRepository = smsLogRepository;
    this.notificationRepository = notificationRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(String... args) throws Exception {
    if (farmerRepository.count() > 0) {
      System.out.println("✓ Database already seeded. Skipping data insertion.");
      return;
    }

    System.out.println("🌾 Seeding Kilimo-Chain database with test data...");

    seedFarmers();
    seedBuyers();
    seedAdmins();
    seedMarketPrices();
    seedHarvests();
    seedBuyerRequests();
    seedTransactions();
    seedSmsLogs();
    seedNotifications();

    System.out.println("✓ Database seeding completed successfully!");
  }

  private void seedFarmers() {
    String[] names = {"John Kipchoge", "Mary Wanjiru", "Samuel Kipkemboi", "Alice Mwende", "David Kiplagat"};
    String[] phones = {"0712345678", "0722334455", "0733445566", "0744556677", "0755667788"};
    String[] crops = {"Maize", "Beans", "Potato", "Wheat", "Tomato"};
    String[] locations = {"Nyeri Town", "Embu Central", "Nakuru West", "Eldoret East", "Kisii North"};
    String[] counties = {"Nyeri", "Embu", "Nakuru", "Uasin Gishu", "Kisii"};

    for (int i = 0; i < names.length; i++) {
      Farmer farmer = new Farmer();
      farmer.setName(names[i]);
      farmer.setPhoneNumber(phones[i]);
      farmer.setMainCrop(crops[i]);
      farmer.setLocation(locations[i]);
      farmer.setCounty(counties[i]);
      farmer.setIsVerified(true);
      farmer.setStatus(FarmerStatus.ACTIVE);
      farmer.setRegisteredAt(LocalDateTime.now().minusDays(i * 10));
      farmerRepository.save(farmer);
    }
    System.out.println("✓ Seeded 5 farmers");
  }

  private void seedBuyers() {
    String[][] buyerData = {
        {"Greenmart Kenya", "greenmart@example.com", "0712111111", "Nairobi"},
        {"Fresh Produce Ltd", "fresh@example.com", "0712222222", "Mombasa"},
        {"Organic Foods Co", "organic@example.com", "0712333333", "Kisumu"},
        {"Urban Harvest", "urban@example.com", "0712444444", "Nairobi"},
        {"Coastal Traders", "coastal@example.com", "0712555555", "Mombasa"}
    };

    for (String[] data : buyerData) {
      Buyer buyer = new Buyer();
      buyer.setName(data[0]);
      buyer.setEmail(data[1]);
      buyer.setPassword(passwordEncoder.encode("Password@123"));
      buyer.setPhoneNumber(data[2]);
      buyer.setCompanyName(data[0]);
      buyer.setCounty(data[3]);
      buyer.setStatus(BuyerStatus.ACTIVE);
      buyer.setRegisteredAt(LocalDateTime.now().minusDays(5));
      buyerRepository.save(buyer);
    }
    System.out.println("✓ Seeded 5 buyers");
  }

  private void seedAdmins() {
    Admin admin = new Admin();
    admin.setName("Admin User");
    admin.setEmail("admin@kilimo-chain.com");
    admin.setPassword(passwordEncoder.encode("Admin@123"));
    admin.setCooperativeName("Kilimo-Chain");
    admin.setRole(Admin.AdminRole.COOPERATIVE_MANAGER);
    adminRepository.save(admin);

    System.out.println("✓ Seeded 1 admin");
  }

  private void seedMarketPrices() {
    String[] crops = {"Maize", "Beans", "Potato", "Wheat", "Tomato"};
    String[] counties = {"Nyeri", "Embu", "Nakuru", "Uasin Gishu", "Kisii"};
    BigDecimal[] prices = {
        new BigDecimal("52.00"),
        new BigDecimal("110.00"),
        new BigDecimal("45.00"),
        new BigDecimal("85.00"),
        new BigDecimal("65.00")
    };

    for (int i = 0; i < crops.length; i++) {
      for (String county : counties) {
        MarketPrice price = new MarketPrice();
        price.setCropName(crops[i]);
        price.setPricePerKg(prices[i]);
        price.setCounty(county);
        price.setUnit("KG");
        price.setUpdatedAt(LocalDateTime.now());
        marketPriceRepository.save(price);
      }
    }
    System.out.println("✓ Seeded 25 market prices");
  }

  private void seedHarvests() {
    var farmers = farmerRepository.findAll();
    String[] crops = {"Maize", "Beans", "Potato", "Wheat", "Tomato"};
    String[] units = {"KG", "Bags", "Crates", "Tons", "Bundles"};

    int count = 0;
    for (int i = 0; i < farmers.size(); i++) {
      Farmer farmer = farmers.get(i);
      for (int j = 0; j < 3; j++) {
        Harvest harvest = new Harvest();
        harvest.setFarmer(farmer);
        harvest.setCropName(crops[j % crops.length]);
        harvest.setCategory("Cereals");
        BigDecimal quantity = new BigDecimal(100 + (i * j * 50));
        harvest.setQuantity(quantity);
        harvest.setAvailableQuantity(quantity);
        harvest.setUnit(units[j % units.length]);
        harvest.setQuantityKg(new BigDecimal(100 + (i * j * 50)));
        harvest.setPricePerUnit(new BigDecimal(50 + (j * 20)));
        harvest.setPricePerKg(new BigDecimal(50 + (j * 20)));
        harvest.setCounty(farmer.getCounty());
        harvest.setHarvestDate(LocalDate.now().minusDays(j));
        harvest.setStatus(j == 0 ? HarvestStatus.AVAILABLE : (j == 1 ? HarvestStatus.REQUESTED : HarvestStatus.SOLD));
        harvest.setListedAt(LocalDateTime.now().minusDays(j * 5));
        harvestRepository.save(harvest);
        count++;
      }
    }
    System.out.println("✓ Seeded " + count + " harvests");
  }

  private void seedBuyerRequests() {
    var buyers = buyerRepository.findAll();
    var harvests = harvestRepository.findByStatus(HarvestStatus.AVAILABLE);

    int count = 0;
    for (int i = 0; i < Math.min(buyers.size(), 3); i++) {
      for (int j = 0; j < Math.min(harvests.size(), 2); j++) {
        BuyerRequest request = new BuyerRequest();
        request.setBuyer(buyers.get(i));
        request.setHarvest(harvests.get(j));
        request.setQuantityRequested(new BigDecimal(50));
        request.setTotalAmount(new BigDecimal(2500));
        request.setStatus(BuyerRequestStatus.PENDING);
        request.setRequestedAt(LocalDateTime.now().minusHours(i * j));
        buyerRequestRepository.save(request);
        count++;
      }
    }
    System.out.println("✓ Seeded " + count + " buyer requests");
  }

  private void seedTransactions() {
    var requests = buyerRequestRepository.findAll();

    int count = 0;
    for (int i = 0; i < Math.min(requests.size(), 3); i++) {
      Transaction transaction = new Transaction();
      transaction.setBuyerRequest(requests.get(i));
      transaction.setMpesaReference("QHJ" + System.currentTimeMillis());
      transaction.setAmount(requests.get(i).getTotalAmount());
      transaction.setStatus(TransactionStatus.COMPLETED);
      transaction.setInitiatedAt(LocalDateTime.now().minusDays(i));
      transaction.setCompletedAt(LocalDateTime.now().minusDays(i).plusHours(1));
      transactionRepository.save(transaction);
      count++;
    }
    System.out.println("✓ Seeded " + count + " transactions");
  }

  private void seedSmsLogs() {
    String[] messages = {
        "Welcome to Kilimo-Chain 🌾",
        "Your harvest MAIZE-500KG has been listed",
        "New buyer request for MAIZE received",
        "Payment received: KES 2500",
        "Market price for MAIZE updated to KES 52/KG"
    };

    int count = 0;
    for (int i = 0; i < 10; i++) {
      SmsLog log = new SmsLog();
      log.setPhoneNumber("0712345678");
      log.setDirection(i % 2 == 0 ? SmsDirection.INBOUND : SmsDirection.OUTBOUND);
      log.setMessageContent(messages[i % messages.length]);
      log.setStatus(SmsStatus.DELIVERED);
      log.setSentAt(LocalDateTime.now().minusHours(i));
      smsLogRepository.save(log);
      count++;
    }
    System.out.println("✓ Seeded " + count + " SMS logs");
  }

  private void seedNotifications() {
    var farmers = farmerRepository.findAll();

    int count = 0;
    for (int i = 0; i < Math.min(farmers.size(), 3); i++) {
      Notification notification = new Notification();
      notification.setRecipientPhone(farmers.get(i).getPhoneNumber());
      notification.setType(NotificationType.LOW_STOCK);
      notification.setMessage("Your MAIZE stock is running low. List more harvests to increase sales.");
      notification.setIsRead(false);
      notification.setDeliveryStatus("DELIVERED");
      notification.setCreatedAt(LocalDateTime.now().minusDays(i));
      notificationRepository.save(notification);
      count++;
    }
    System.out.println("✓ Seeded " + count + " notifications");
  }
}
