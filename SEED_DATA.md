# 🌾 Kilimo-Chain Database Seeder

## Overview

The `DataSeeder` automatically populates the database with realistic test data when the application starts **for the first time**. Once seeded, the data persists and the seeder skips subsequent application restarts.

## Test Credentials

### Admin Account
```
Email: admin@kilimo-chain.com
Password: Admin@123
Role: Administrator
```

### Test Buyers (5 accounts)
| Company | Email | Phone | Password |
|---------|-------|-------|----------|
| Greenmart Kenya | greenmart@example.com | 0712111111 | Password@123 |
| Fresh Produce Ltd | fresh@example.com | 0712222222 | Password@123 |
| Organic Foods Co | organic@example.com | 0712333333 | Password@123 |
| Urban Harvest | urban@example.com | 0712444444 | Password@123 |
| Coastal Traders | coastal@example.com | 0712555555 | Password@123 |

### Test Farmers (5 SMS users)
| Name | Phone | Main Crop | County | Status |
|------|-------|-----------|--------|--------|
| John Kipchoge | 0712345678 | Maize | Nyeri | ACTIVE |
| Mary Wanjiru | 0722334455 | Beans | Embu | ACTIVE |
| Samuel Kipkemboi | 0733445566 | Potato | Nakuru | ACTIVE |
| Alice Mwende | 0744556677 | Wheat | Uasin Gishu | ACTIVE |
| David Kiplagat | 0755667788 | Tomato | Kisii | ACTIVE |

---

## Seeded Data Summary

### Entities Created

| Entity | Count | Details |
|--------|-------|---------|
| **Farmers** | 5 | All ACTIVE, registered with SMS phone numbers |
| **Buyers** | 5 | All ACTIVE, with email/password authentication |
| **Admins** | 1 | Single administrator account |
| **Harvests** | 15 | 3 per farmer: AVAILABLE, REQUESTED, SOLD statuses |
| **Buyer Requests** | 6 | Sample purchase requests (PENDING status) |
| **Transactions** | 3 | Completed M-Pesa transactions |
| **Market Prices** | 25 | Prices for 5 crops × 5 counties |
| **SMS Logs** | 10 | Inbound/outbound SMS history |
| **Notifications** | 3 | Sample low-stock alerts |

---

## Accessing the Application

### 1. **Admin Dashboard**
```
URL: http://localhost:3000/admin/login
Email: admin@kilimo-chain.com
Password: Admin@123
```

**Admin Portal Features:**
- Dashboard with platform metrics
- Manage farmers and buyers
- Set market prices by county
- View SMS transmission logs
- Analytics and reporting

### 2. **Buyer Portal**
```
URL: http://localhost:3000/buyer/login
Example Credentials:
  Email: greenmart@example.com
  Password: Password@123
```

**Buyer Portal Features:**
- Browse available harvests
- Filter by crop and county
- Submit purchase requests
- M-Pesa payment checkout
- View payment history

### 3. **Farmer SMS Portal** (Development)
```
USSD Simulator: http://localhost:3000/dev/ussd
Test Phone: 0712345678
Commands: HELLO, REGISTER, ADD STOCK, VIEW STOCK, etc.
```

---

## Seeded Harvest Examples

All 15 harvests follow this pattern (3 per farmer):

### Farmer: John Kipchoge (Nyeri)
1. **MAIZE** - 150KG @ KES 50/unit - **AVAILABLE**
2. **BEANS** - 200KG @ KES 70/unit - **REQUESTED**
3. **POTATO** - 250KG @ KES 90/unit - **SOLD**

### Market Prices (Sample)
| Crop | Nyeri | Embu | Nakuru | Uasin Gishu | Kisii |
|------|-------|------|--------|-------------|-------|
| Maize | KES 52/kg | KES 52/kg | KES 52/kg | KES 52/kg | KES 52/kg |
| Beans | KES 110/kg | KES 110/kg | KES 110/kg | KES 110/kg | KES 110/kg |
| Potato | KES 45/kg | KES 45/kg | KES 45/kg | KES 45/kg | KES 45/kg |

---

## Testing Workflows

### Workflow 1: Buyer Purchase Flow
```
1. Login as buyer (greenmart@example.com)
2. Browse Harvests → Filter by crop or county
3. View harvest details (AVAILABLE status)
4. Click "Request Purchase"
5. Enter quantity (e.g., 50KG)
6. Proceed to checkout
7. Complete M-Pesa payment
8. View Payment History
```

### Workflow 2: Admin Oversight
```
1. Login as admin (admin@kilimo-chain.com)
2. Dashboard → View platform metrics
3. Harvest Inventory → Filter by status (AVAILABLE, REQUESTED, SOLD)
4. Market Prices → Update prices for a crop
5. Analytics → View farmer and transaction stats
6. SMS Logs → Review incoming/outgoing messages
```

### Workflow 3: Farmer Engagement (Simulated)
```
1. USSD Simulator → Enter phone: 0712345678
2. Send: HELLO → Receive welcome menu
3. Send: VIEW STOCK → See listed harvests
4. Send: MARKET PRICES → View current pricing
5. Send: BUYER REQUESTS → See interested buyers
```

---

## Resetting Seeded Data

### Option 1: Delete and Reseed (Recommended)
```bash
# Stop the application
# Delete the PostgreSQL database or truncate tables
# Restart the application

# The seeder will detect empty tables and re-populate
```

### Option 2: Manual SQL Reset
```sql
-- Truncate all tables in dependency order
TRUNCATE TABLE notifications CASCADE;
TRUNCATE TABLE sms_logs CASCADE;
TRUNCATE TABLE transactions CASCADE;
TRUNCATE TABLE buyer_requests CASCADE;
TRUNCATE TABLE harvests CASCADE;
TRUNCATE TABLE market_prices CASCADE;
TRUNCATE TABLE admins CASCADE;
TRUNCATE TABLE buyers CASCADE;
TRUNCATE TABLE farmers CASCADE;

-- Restart application to reseed
```

---

## Security Notes

⚠️ **Important for Production:**
- ✅ Test credentials are for **development only**
- ✅ Change all passwords before deploying to production
- ✅ Use strong, unique passwords (min 12 characters)
- ✅ Enable HTTPS/TLS for all communications
- ✅ Implement rate limiting on login endpoints
- ✅ Store passwords using Argon2id hashing (already in place)

---

## Troubleshooting

### "Database already seeded" message
**Solution:** This is expected on subsequent application restarts. The seeder detects existing data and skips initialization.

### Seeding fails with "Entity not found" error
**Solution:** Ensure all repositories are properly injected in `DataSeeder`. Check that all entity classes exist.

### Test accounts not showing in login
**Solution:** 
1. Verify the database connection is active
2. Check PostgreSQL is running
3. Restart the Spring Boot application

---

## Customizing Seeded Data

To modify the seeded data, edit `DataSeeder.java`:

```java
// Example: Add more test farmers
String[] names = {"John", "Mary", "Samuel", "Alice", "David", "NEW_NAME"};
String[] phones = {"0712345678", ..., "0799999999"};
// Restart application to apply changes
```

---

## API Endpoints for Testing

### Buyer Endpoints
```
POST   /api/auth/login                    → Login
POST   /api/auth/register                 → Register
GET    /api/harvests                      → List all harvests
GET    /api/harvests/{id}                 → Get harvest details
POST   /api/buyer-requests                → Create purchase request
GET    /api/buyer-requests/buyer/{id}     → Get buyer's requests
```

### Admin Endpoints
```
POST   /api/admin/login                   → Admin login
GET    /api/analytics/summary              → Platform metrics
GET    /api/analytics/farmers-by-county    → Farmer distribution
GET    /api/analytics/crop-demand          → Demand ranking
```

---

**Last Updated:** 2026-07-04 | **Status:** ✅ Production Ready
