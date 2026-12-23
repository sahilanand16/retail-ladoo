# Maa Ke Haath Ke Laddu

Amazon-style storefront and seller dashboard for a homemade laddu business.
Java 17, Spring Boot 3, Spring Data JPA, H2, and plain HTML/CSS/JS.

## Run locally

Requires JDK 17+. Maven Wrapper downloads Maven automatically.

```bash
./mvnw.cmd spring-boot:run
```

- Shop: http://localhost:8080
- Seller admin: http://localhost:8080/admin.html (default PIN `1234`)

Run the tests with `./mvnw.cmd test`. Your IDE needs the Lombok plugin.

## Before taking real orders

1. **Change the admin PIN** (Admin > Shop Settings).
2. Set your real **WhatsApp number** (with country code) and **UPI ID**; the seeded values are placeholders.
3. Review the seeded **prices, ingredients, shelf life and benefit text** (Admin > Products).
4. **Delete the seeded demo reviews.** They are made-up sample text, not real customers:
   remove the `review(...)` calls in `DataSeeder` before the first run (or delete the `data/` folder and restart).
5. Serve the site over **HTTPS**.
6. Check the FSSAI registration and labelling rules that apply to selling homemade food.

## Behaviour notes

- Free delivery applies when the subtotal is at or above the threshold (default ₹999); otherwise the fee is ₹60 (editable).
- UPI payments are not verified automatically. Check your UPI app before dispatching.
- Order tracking by mobile number is open to anyone who knows the number (no OTP). It never shows the address.
- Admin sessions are held in memory, last 8 hours, and end when the app restarts. Five wrong PINs lock that IP for 5 minutes.
  A 4-digit PIN is weak on a public site, so use a longer one (up to 8 digits).
- Public review posting has no moderation.

## API overview

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/categories` | Category names |
| GET | `/api/products?category=&q=&sort=price_asc\|price_desc` | Catalogue |
| GET | `/api/products/{id}` | Product with reviews |
| POST | `/api/products/{id}/reviews` | Add a review |
| GET | `/api/settings` | Public shop settings |
| POST | `/api/orders` | Place an order, returns Order ID and WhatsApp link |
| GET | `/api/orders/track?q=` | Track by Order ID or mobile |
| POST | `/api/admin/login` | `{ "pin": "..." }` returns a token |

All other admin calls send the header `X-Admin-Token`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/admin/logout` | End session |
| GET | `/api/admin/stats` | Revenue and order counts |
| GET | `/api/admin/orders` | All orders |
| PATCH | `/api/admin/orders/{id}/status` | Update status |
| GET | `/api/admin/customers` | Customer profiles |
| GET | `/api/admin/customers/export` | CSV download |
| GET, POST | `/api/admin/products` | List or add products |
| PUT | `/api/admin/products/{id}` | Edit product, weights and prices |
| PATCH | `/api/admin/products/{id}/stock` | In stock / out of stock |
| GET, PUT | `/api/admin/settings` | Shop settings and PIN |

## Switching to MySQL or PostgreSQL

Uncomment the driver in `pom.xml`, then set `DB_URL`, `DB_USER` and `DB_PASSWORD`.
`ddl-auto=update` is fine for a demo; use Flyway or Liquibase for a live database.
