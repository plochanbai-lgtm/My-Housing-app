# Lochan's Housing App — Java Spring Boot (All 195 Countries)

This project runs **Lochan's Housing App** from IntelliJ IDEA with:
- **All 195 countries** (local currency, scaled chat/listing fee `10`, Pro subscription `100/mo`, `mi`/`km` units, regional payment rail info)
- **AI Auto-Approval Engine** (checks suspicious prices, scam keywords, duplicate photo hashes, owner ID & proof docs; auto-approves safe listings at score `>= 75`, flags risky ones for quick review)
- **Report Fake + Auto-Freeze** (reporting a fake house immediately freezes escrow payouts and auto-hides the listing after `2` reports)
- **Escrow-Style Hold & Refund** (holds online money first using Stripe `capture_method=manual`; only releases to the owner when the buyer confirms the house is real, and refunds straight back to the buyer if it's confirmed fake)
- **Built-in Web App Frontend** (`src/main/resources/static/index.html` — already included!)

---

## 1. Run in IntelliJ IDEA (Takes ~2 Minutes)
1. Unzip `lochans-housing-java.zip`.
2. Open **IntelliJ IDEA** -> **Open** -> select the unzipped `lochans-housing-java` folder.
3. Wait a moment for Maven to download Spring Boot dependencies (make sure **Java 17+** is selected under *File -> Project Structure*).
4. Open `src/main/java/com/lochan/housing/LochanHousingApplication.java` and click the green **Run** ▶ button.
5. Open your browser to: **http://localhost:8080**

Useful API endpoints to test:
- `GET http://localhost:8080/api/health`
- `GET http://localhost:8080/api/countries` (all 195 countries!)
- `GET http://localhost:8080/api/listings`
- `POST http://localhost:8080/api/listings` (submits a house and runs AI auto-approval automatically)
- `POST http://localhost:8080/api/listings/{id}/report` (reports fake house, freezes payouts, auto-hides at 2 reports)
- `POST http://localhost:8080/api/payments/escrow-hold`
- `POST http://localhost:8080/api/payments/{id}/confirm-real`
- `POST http://localhost:8080/api/payments/{id}/refund-fake`

---

## 2. How Real Payments & Refunds Work (Safe Mode vs. Live Mode)
- By default, `STRIPE_SECRET_KEY` is blank so the app runs safely in **DEMO_SAFE** mode (zero real charges, zero fake card inputs).
- When you're ready for real money:
  1. Create a **Stripe** account (and enable **Stripe Connect** to pay owners globally; for India-only local UPI/cards, pair with **Razorpay Route**).
  2. Set the environment variable `STRIPE_SECRET_KEY=sk_test_...` (use `sk_test_` first to test!).
  3. The backend uses `capture_method=manual` so buyer money is **held first**, released only on `confirm-real`, and canceled/refunded automatically on `refund-fake`.

## 3. How to Add Live AI Photo & ID Verification
`AiApprovalService.java` handles the fast fraud checks locally (price vs area average, scam phrases, duplicate image hash, owner ID/proof presence).
To add live vision AI later (for checking real walkthrough videos, stolen listing photos, or utility-bill OCR), plug in the **Gemini Vision API** or **OpenAI Vision API** inside `AiApprovalService.evaluateListing(...)`.

## 4. Go Live for Users Worldwide
1. Create a free PostgreSQL database on **Supabase** and run `src/main/resources/schema-postgres.sql`.
2. Push this folder to **GitHub**.
3. Deploy on **Render** or **Railway** with `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `STRIPE_SECRET_KEY`.
