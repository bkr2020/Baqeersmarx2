# Baqeer SmartX WiFi — Dedicated Payments & VTU Backend

This standalone Node.js backend belongs exclusively to the **Baqeer SmartX WiFi Voucher Store** Android app. It powers:
- **QuivoNg Dedicated Virtual Accounts** (`POST /wallet/virtual-account`)
- **QuivoNg Deposit Webhooks** (`POST /webhooks/quivong` — HMAC-SHA512 verified)
- **Live Data Delivery** (`POST /vtu/data` — MTN, Airtel, Glo, 9mobile)
- **Live Airtime Delivery** (`POST /vtu/airtime` — MTN, Airtel, Glo, 9mobile)
- **Instant WiFi Voucher Checkout** (`POST /vouchers/purchase` — atomic wallet debit & voucher assignment)
- **Health Check** (`GET /health`)

## Where to Put Your API Keys

Never put live secret keys inside the Android app or AI Studio Secrets. Put them in your backend server's **Environment Variables** (see `backend/.env.example`):

1. **QuivoNg (Virtual Accounts & Deposit Webhooks)**
   - `QUIVONG_PUBLIC_KEY` (`QVPK_...`)
   - `QUIVONG_SECRET_KEY` (`QVSK_...`)
   - `QUIVONG_BUSINESS_ID` (your approved Business ID from QuivoNg Business Dashboard, e.g. `QVO-XXXX`)
   - `QUIVONG_VA_ENDPOINT_PATH=/api/v1/public/virtual-accounts` (official QuivoNg public virtual account endpoint)
   - `QUIVONG_VA_BANKS=palmpay,moniepoint,wema` (supported: `palmpay`, `moniepoint`, `wema`, `sterling`, `fidelity`)
2. **VTU.ng Partner API v1 (Data & Airtime)**
   - `VTU_API_BASE`: `https://api.vtu.ng/v1` (Live) or `https://sandbox.vtu.ng/v1` (Sandbox)
   - `VTU_API_KEY`: `vtu_sk_live_...` (Live) or `vtu_sk_test_...` (Sandbox) — enable scopes `bills:read`, `bills:write`, `wallet:read`, `transactions:read`
   - `VTU_WEBHOOK_SECRET`: optional separate webhook secret (defaults to `VTU_API_KEY`)
   - `VTU_DATA_ENDPOINT_PATH=/bills/data` and `VTU_AIRTIME_ENDPOINT_PATH=/bills/airtime`
   - `VTU_DATA_PLAN_MAP_JSON`: maps app IDs (`mtn_500mb`..`mtn_10gb`, `air_500mb`..`air_10gb`, `glo_500mb`..`glo_10gb`, `9mob_500mb`..`9mob_10gb`) to VTU.ng `variation_code` values (fetch via `GET /vtu/plans?network=MTN`)
   - `VTU_NETWORK_ID_MAP_JSON`: optional override (defaults to `{"MTN":"mtn","AIRTEL":"airtel","GLO":"glo","9MOBILE":"t2mobile"}`)
   - **VTU.ng Webhook URL**: `https://<your-backend-domain>/webhooks/vtu` (subscribe to `transaction.completed`, `transaction.failed`, `transaction.refunded`, `transaction.cancelled`)
3. **Firebase Admin SDK**
   - `FIREBASE_PROJECT_ID=gen-lang-client-0454900360`
   - `FIRESTORE_DATABASE_ID=ai-studio-android-baqeersm-7ff391c8-d620-4c25-a915-9963ac2243e6`
   - `FIREBASE_SERVICE_ACCOUNT_JSON` (from Firebase Console → Project Settings → Service Accounts → *Generate new private key*)

## Quick Deploy (Render)

1. Push this project to GitHub.
2. On [Render](https://render.com), choose **New → Blueprint** and select this repo (it automatically reads `backend/render.yaml` and prompts you for each secret slot above).
3. Copy your new HTTPS URL (e.g., `https://baqeer-smartx-backend.onrender.com`).
4. Paste that single URL into **AI Studio → Settings → Secrets** as `PAYMENTS_BACKEND_URL`.
5. In your **QuivoNg Dashboard → Webhooks**, set the Endpoint URL to:
   `https://<your-backend-domain>/webhooks/quivong`

## Alternative Deploy (Google Cloud Run)

From the `backend/` folder:
```bash
gcloud run deploy baqeer-smartx-backend --source . --region europe-west2 --allow-unauthenticated
```
Then set the environment variables listed above on the Cloud Run service.
