"use strict";

require("dotenv").config();

const crypto = require("crypto");
const express = require("express");
const cors = require("cors");
const helmet = require("helmet");
const { initializeApp, applicationDefault, cert } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

// --- CONFIGURATION ---
const PORT = parseInt(process.env.PORT || "8080", 10);
const FIREBASE_PROJECT_ID = process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0454900360";
const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-baqeersm-7ff391c8-d620-4c25-a915-9963ac2243e6";

const QUIVONG_API_BASE = (process.env.QUIVONG_API_BASE || "https://api.quivong.com").replace(/\/+$/, "");
const QUIVONG_PUBLIC_KEY = (process.env.QUIVONG_PUBLIC_KEY || "").trim();
const QUIVONG_SECRET_KEY = (process.env.QUIVONG_SECRET_KEY || "").trim();
const QUIVONG_BUSINESS_ID = (process.env.QUIVONG_BUSINESS_ID || "").trim();
const QUIVONG_VA_ENDPOINT_PATH =
  process.env.QUIVONG_VA_ENDPOINT_PATH || "/api/v1/public/virtual-accounts";
const QUIVONG_ALLOWED_BANKS = new Set(["palmpay", "moniepoint", "wema", "sterling", "fidelity"]);
const QUIVONG_VA_BANKS = (process.env.QUIVONG_VA_BANKS || "palmpay,moniepoint,wema")
  .split(",")
  .map((s) => s.trim().toLowerCase())
  .filter((s) => QUIVONG_ALLOWED_BANKS.has(s));
if (QUIVONG_VA_BANKS.length === 0) QUIVONG_VA_BANKS.push("palmpay");

const QUIVONG_BANK_LABELS = {
  palmpay: "PalmPay",
  moniepoint: "Moniepoint MFB",
  wema: "Wema Bank",
  sterling: "Sterling Bank",
  fidelity: "Fidelity Bank",
};

function formatQuivongBankName(raw) {
  const clean = String(raw || "").trim();
  const mapped = QUIVONG_BANK_LABELS[clean.toLowerCase()];
  if (mapped) return mapped;
  return clean ? clean.charAt(0).toUpperCase() + clean.slice(1) : "Virtual Bank";
}

const VTU_API_BASE = (process.env.VTU_API_BASE || "").trim().replace(/\/+$/, "");
const VTU_API_KEY = (process.env.VTU_API_KEY || "").trim();
const VTU_AUTH_SCHEME = (process.env.VTU_AUTH_SCHEME || "Bearer").trim();
const VTU_DATA_ENDPOINT_PATH = process.env.VTU_DATA_ENDPOINT_PATH || "/data";
const VTU_AIRTIME_ENDPOINT_PATH = process.env.VTU_AIRTIME_ENDPOINT_PATH || "/airtime";

function safeParseJsonMap(raw) {
  if (!raw || !raw.trim()) return {};
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" && !Array.isArray(parsed) ? parsed : {};
  } catch {
    return {};
  }
}

const VTU_DATA_PLAN_MAP = safeParseJsonMap(process.env.VTU_DATA_PLAN_MAP_JSON);
const VTU_NETWORK_ID_MAP = safeParseJsonMap(process.env.VTU_NETWORK_ID_MAP_JSON);

const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);

const ALLOWED_NETWORKS = new Set(["MTN", "AIRTEL", "GLO", "9MOBILE"]);
const VALID_DOC_ID = /^[a-zA-Z0-9_-]{1,128}$/;
const VALID_PHONE = /^(?:\+?234|0)[789][01]\d{8}$/;

// --- FIREBASE ADMIN INIT ---
function buildFirebaseCredential() {
  const rawJson = (process.env.FIREBASE_SERVICE_ACCOUNT_JSON || "").trim();
  if (rawJson) {
    return cert(JSON.parse(rawJson));
  }
  return applicationDefault();
}

const firebaseApp = initializeApp({
  projectId: FIREBASE_PROJECT_ID,
  credential: buildFirebaseCredential(),
});
const auth = getAuth(firebaseApp);
const db = getFirestore(firebaseApp, FIRESTORE_DATABASE_ID);

// --- HELPERS ---
function isSafeHttpsUrl(urlString, allowedHostSuffixes = []) {
  let parsed;
  try {
    parsed = new URL(urlString);
  } catch {
    return false;
  }
  if (parsed.protocol !== "https:") return false;
  const host = parsed.hostname.toLowerCase();
  if (
    host === "localhost" ||
    host === "127.0.0.1" ||
    host === "::1" ||
    host === "169.254.169.254" ||
    /^10\./.test(host) ||
    /^192\.168\./.test(host) ||
    /^172\.(1[6-9]|2\d|3[01])\./.test(host)
  ) {
    return false;
  }
  if (allowedHostSuffixes.length > 0) {
    return allowedHostSuffixes.some((suffix) => host === suffix || host.endsWith("." + suffix));
  }
  return true;
}

function normalizePhone(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  if (digits.startsWith("234") && digits.length === 13) return "0" + digits.slice(3);
  return digits;
}

function newId(prefix) {
  return `${prefix}_${Date.now()}_${crypto.randomBytes(6).toString("hex")}`;
}

function timingSafeHexEqual(a, b) {
  const bufA = Buffer.from(String(a || "").toLowerCase(), "utf8");
  const bufB = Buffer.from(String(b || "").toLowerCase(), "utf8");
  if (bufA.length === 0 || bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

/**
 * Verifies QuivoNg HMAC-SHA512 webhook signature of `${timestamp}.${rawBody}`.
 * Rejects missing, malformed, or mismatched signatures.
 */
function verifyQuivongSignature(req, rawBodyBuffer) {
  if (!QUIVONG_SECRET_KEY) return { ok: false, reason: "QUIVONG_SECRET_KEY not configured" };

  const sigHeader = String(req.headers["x-quivong-signature"] || "").trim();
  const tsHeader = String(
    req.headers["x-quivong-timestamp"] || req.headers["x-webhook-timestamp"] || ""
  ).trim();

  if (!sigHeader) return { ok: false, reason: "Missing X-quivong-Signature header" };

  let timestamp = tsHeader;
  let signature = sigHeader;

  // Support "t=<timestamp>,v1=<hex>" style headers as well as separate headers
  if (sigHeader.includes("=") && sigHeader.includes(",")) {
    const parts = Object.fromEntries(
      sigHeader.split(",").map((pair) => {
        const idx = pair.indexOf("=");
        return idx > -1 ? [pair.slice(0, idx).trim(), pair.slice(idx + 1).trim()] : ["", ""];
      })
    );
    if (parts.t) timestamp = parts.t;
    if (parts.v1 || parts.sig || parts.s) signature = parts.v1 || parts.sig || parts.s;
  }

  // Optional replay-window protection (10 minutes) when timestamp is unix seconds/ms
  if (timestamp && /^\d+$/.test(timestamp)) {
    const tsNum = Number(timestamp);
    const tsMs = tsNum > 1e12 ? tsNum : tsNum * 1000;
    if (Math.abs(Date.now() - tsMs) > 10 * 60 * 1000) {
      return { ok: false, reason: "Webhook timestamp outside allowed 10-minute window" };
    }
  }

  const rawBodyStr = rawBodyBuffer.toString("utf8");
  const signedPayload = timestamp ? `${timestamp}.${rawBodyStr}` : rawBodyStr;

  const expectedHmac = crypto
    .createHmac("sha512", QUIVONG_SECRET_KEY)
    .update(signedPayload, "utf8")
    .digest("hex");

  if (!timingSafeHexEqual(expectedHmac, signature)) {
    return { ok: false, reason: "Invalid webhook signature" };
  }
  return { ok: true };
}

// --- MIDDLEWARE ---
const app = express();
app.set("trust proxy", true);
app.use(helmet());

// Do not allow wildcard CORS on authenticated routes
app.use(
  cors({
    origin(origin, callback) {
      // Allow native mobile clients (no Origin header) and explicitly allowlisted web origins
      if (!origin || ALLOWED_ORIGINS.includes(origin)) {
        return callback(null, true);
      }
      return callback(new Error("Origin not allowed by CORS policy"));
    },
    methods: ["GET", "POST"],
    allowedHeaders: ["Content-Type", "Authorization"],
  })
);

// Verify Firebase ID Token + ACTIVE Firestore profile on protected routes
async function requireActiveUser(req, res, next) {
  try {
    const header = String(req.headers.authorization || "");
    if (!header.startsWith("Bearer ")) {
      return res.status(401).json({ success: false, message: "Missing Bearer ID token." });
    }
    const idToken = header.slice(7).trim();
    if (!idToken) {
      return res.status(401).json({ success: false, message: "Empty Bearer ID token." });
    }
    const decoded = await auth.verifyIdToken(idToken, true);
    const userSnap = await db.collection("users").doc(decoded.uid).get();
    if (!userSnap.exists || userSnap.data().status !== "ACTIVE") {
      return res.status(403).json({ success: false, message: "Account is not active." });
    }
    req.user = {
      uid: decoded.uid,
      email: userSnap.data().email || decoded.email || "",
      displayName: userSnap.data().displayName || decoded.name || "User",
      role: userSnap.data().role || "AGENT",
      phone: userSnap.data().phone || "",
    };
    return next();
  } catch (err) {
    return res.status(401).json({ success: false, message: "Invalid or expired Firebase ID token." });
  }
}

// --- HEALTH CHECK ---
app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    service: "baqeer-smartx-payments-backend",
    quivongConfigured: Boolean(QUIVONG_PUBLIC_KEY && QUIVONG_SECRET_KEY && QUIVONG_BUSINESS_ID),
    quivongHasPublicKey: Boolean(QUIVONG_PUBLIC_KEY),
    quivongHasSecretKey: Boolean(QUIVONG_SECRET_KEY),
    quivongHasBusinessId: Boolean(QUIVONG_BUSINESS_ID),
    vaEndpointPath: QUIVONG_VA_ENDPOINT_PATH,
    vaBanks: QUIVONG_VA_BANKS,
    vtuConfigured: Boolean(VTU_API_BASE && VTU_API_KEY),
    databaseId: FIRESTORE_DATABASE_ID,
  });
});

// --- 1. QUIVONG WEBHOOK (RAW BODY REQUIRED FOR HMAC-SHA512) ---
app.post(
  "/webhooks/quivong",
  express.raw({ type: "application/json", limit: "256kb" }),
  async (req, res) => {
    const rawBody = Buffer.isBuffer(req.body) ? req.body : Buffer.alloc(0);
    const verification = verifyQuivongSignature(req, rawBody);
    if (!verification.ok) {
      return res.status(401).json({ success: false, message: verification.reason });
    }

    let payload;
    try {
      payload = JSON.parse(rawBody.toString("utf8"));
    } catch {
      return res.status(400).json({ success: false, message: "Invalid JSON payload." });
    }

    const data = payload.data || payload;
    const eventType = String(payload.event || payload.type || "").toLowerCase();
    const status = String(data.status || payload.status || "").toLowerCase();

    // Only credit completed inbound transfers / deposits
    const isDepositEvent =
      eventType.includes("credit") ||
      eventType.includes("deposit") ||
      eventType.includes("payment") ||
      eventType.includes("transfer") ||
      eventType.includes("charge.success");
    if (isDepositEvent && status && !["success", "successful", "completed", "paid"].includes(status)) {
      return res.status(200).json({ success: true, ignored: true, reason: "Non-success status" });
    }

    const accountNumber = String(
      data.accountNumber ||
        data.account_number ||
        data.destinationAccountNumber ||
        data.virtualAccountNumber ||
        ""
    ).trim();
    const customerEmail = String(
      data.customer_email || data.customerEmail || data.email || ""
    )
      .trim()
      .toLowerCase();
    const idempotencyKey = String(
      req.headers["x-quivong-idempotency-key"] || ""
    )
      .trim()
      .slice(0, 128);
    const reference = String(
      data.reference ||
        data.transactionReference ||
        data.tx_ref ||
        idempotencyKey ||
        payload.id ||
        ""
    )
      .trim()
      .slice(0, 128);
    const amountRaw = Number(data.amount ?? data.amountNgn ?? data.settledAmount ?? 0);
    const amountNgn = Math.round(amountRaw);
    const dedupKey = idempotencyKey || reference;

    if ((!accountNumber && !customerEmail) || !dedupKey || !Number.isFinite(amountNgn) || amountNgn <= 0) {
      return res.status(400).json({
        success: false,
        message: "Webhook missing account_number/customer_email, reference, or positive amount.",
      });
    }

    try {
      const safeWebhookId = crypto.createHash("sha256").update(dedupKey).digest("hex").slice(0, 40);
      const webhookDocRef = db.collection("processed_webhooks").doc(`qv_${safeWebhookId}`);

      // Match wallet by dedicated virtual account number first, fallback to customer_email
      // (QuivoNg payment.received webhook payloads include data.customer_email)
      let walletDoc = null;
      if (accountNumber) {
        const byAccount = await db
          .collection("wallets")
          .where("vaAccountNumber", "==", accountNumber)
          .limit(1)
          .get();
        if (!byAccount.empty) walletDoc = byAccount.docs[0];
      }
      if (!walletDoc && customerEmail) {
        const byEmail = await db
          .collection("wallets")
          .where("userEmail", "==", customerEmail)
          .limit(1)
          .get();
        if (!byEmail.empty) walletDoc = byEmail.docs[0];
      }

      if (!walletDoc) {
        return res.status(200).json({
          success: true,
          ignored: true,
          reason: "No wallet matched virtual account number or customer_email",
        });
      }

      const walletRef = walletDoc.ref;
      const result = await db.runTransaction(async (tx) => {
        const seen = await tx.get(webhookDocRef);
        if (seen.exists) {
          return { duplicate: true };
        }

        const walletSnap = await tx.get(walletRef);
        if (!walletSnap.exists) {
          throw new Error("Wallet document missing");
        }
        const w = walletSnap.data();
        const before = Number(w.balanceNgn || 0);
        const totalFunded = Number(w.totalFundedNgn || 0);
        const after = before + amountNgn;

        tx.set(webhookDocRef, {
          provider: "quivong",
          reference,
          accountNumber,
          userId: w.userId,
          amountNgn,
          createdAt: FieldValue.serverTimestamp(),
        });

        tx.update(walletRef, {
          balanceNgn: after,
          totalFundedNgn: totalFunded + amountNgn,
          updatedAt: FieldValue.serverTimestamp(),
        });

        const labelRef = accountNumber || w.vaAccountNumber || customerEmail;
        const txId = newId("tx");
        tx.set(db.collection("wallet_transactions").doc(txId), {
          userId: w.userId,
          userName: String(w.userName || "User").slice(0, 80),
          type: "DEPOSIT",
          direction: "CREDIT",
          amountNgn,
          balanceBeforeNgn: before,
          balanceAfterNgn: after,
          reference,
          description: `QuivoNg Virtual Account deposit (${labelRef})`.slice(0, 300),
          status: "COMPLETED",
          actorUid: "SYSTEM_QUIVONG",
          createdAt: FieldValue.serverTimestamp(),
        });

        tx.set(db.collection("notifications").doc(newId("ntf")), {
          recipientUid: w.userId,
          title: "Wallet Funded",
          message: `₦${amountNgn.toLocaleString("en-NG")} received via Virtual Account (${accountNumber}). New balance: ₦${after.toLocaleString("en-NG")}.`.slice(0, 300),
          type: "WALLET_FUNDED",
          read: false,
          referenceId: txId,
          createdAt: FieldValue.serverTimestamp(),
        });

        tx.set(db.collection("audit_logs").doc(newId("log")), {
          actorUid: "SYSTEM_QUIVONG",
          actorName: "QuivoNg Webhook",
          actorRole: "SYSTEM",
          action: "WALLET_AUTO_CREDIT",
          targetType: "WALLET",
          targetId: w.userId,
          details: `Auto-credited ₦${amountNgn} (Ref: ${reference}) via VA ${accountNumber}`.slice(0, 400),
          createdAt: FieldValue.serverTimestamp(),
        });

        return { duplicate: false, balanceAfterNgn: after };
      });

      return res.status(200).json({ success: true, ...result });
    } catch (err) {
      console.error("[QuivoNg Webhook Error]", err.message);
      return res.status(500).json({ success: false, message: "Failed to process deposit." });
    }
  }
);

// JSON parser for all non-webhook endpoints
app.use(express.json({ limit: "64kb" }));

// --- 2. GENERATE / FETCH DEDICATED VIRTUAL ACCOUNT ---
app.post("/wallet/virtual-account", requireActiveUser, async (req, res) => {
  const missing = [];
  if (!QUIVONG_PUBLIC_KEY) missing.push("QUIVONG_PUBLIC_KEY");
  if (!QUIVONG_SECRET_KEY) missing.push("QUIVONG_SECRET_KEY");
  if (!QUIVONG_BUSINESS_ID) missing.push("QUIVONG_BUSINESS_ID");
  if (missing.length > 0) {
    return res.status(503).json({
      success: false,
      message: `Missing server env var(s): ${missing.join(", ")}.`,
    });
  }

  const targetUrl = `${QUIVONG_API_BASE}${QUIVONG_VA_ENDPOINT_PATH.startsWith("/") ? "" : "/"}${QUIVONG_VA_ENDPOINT_PATH}`;
  if (!isSafeHttpsUrl(targetUrl, ["quivong.com"])) {
    return res.status(500).json({ success: false, message: "Invalid QuivoNg API URL configuration." });
  }

  const uid = req.user.uid;
  const email = String(req.body.email || req.user.email || "").trim().toLowerCase().slice(0, 160);
  const name = String(req.body.name || req.user.displayName || "Customer").trim().slice(0, 80);
  const phone = normalizePhone(req.body.phone || req.user.phone || "");
  const idNumber = String(req.body.idNumber || "").trim().slice(0, 32);
  const idType = String(req.body.idType || "").trim().toLowerCase().slice(0, 16);

  try {
    const walletRef = db.collection("wallets").doc(uid);
    const existingSnap = await walletRef.get();
    if (existingSnap.exists) {
      const existing = existingSnap.data();
      if (existing.vaStatus === "ACTIVE" && existing.vaAccountNumber) {
        return res.json({
          success: true,
          data: {
            bankName: existing.vaBankName,
            accountNumber: existing.vaAccountNumber,
            accountName: existing.vaAccountName || name,
            reference: existing.vaReference || `QV_${existing.vaAccountNumber}`,
          },
        });
      }
    }

    const qvRef = `BSMX_VA_${uid.slice(0, 16)}_${Date.now()}`;
    const qvBody = {
      business_id: QUIVONG_BUSINESS_ID,
      banks: QUIVONG_VA_BANKS,
      customer_name: name,
      email,
      phone,
      currency: "NGN",
    };
    if (idNumber && idType) {
      qvBody.id_number = idNumber;
      qvBody.id_type = idType;
    }

    const qvRes = await fetch(targetUrl, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
        "X-Public-Key": QUIVONG_PUBLIC_KEY,
        "X-Secret-Key": QUIVONG_SECRET_KEY,
      },
      body: JSON.stringify(qvBody),
    });

    const qvJson = await qvRes.json().catch(() => ({}));
    if (!qvRes.ok || String(qvJson.status || "").toLowerCase() === "failed") {
      return res.status(502).json({
        success: false,
        message: qvJson.message || `QuivoNg rejected virtual account request (HTTP ${qvRes.status}).`,
      });
    }

    const d = qvJson.data || qvJson;
    const accounts = Array.isArray(d.accounts) ? d.accounts : [];
    const primary =
      accounts.find((a) => String(a.status || "").toLowerCase() === "active" && a.account_number) ||
      accounts[0] ||
      d;

    const bankName = formatQuivongBankName(
      primary.bank_name || primary.bankName || primary.bank || ""
    ).slice(0, 80);
    const accountNumber = String(primary.account_number || primary.accountNumber || "")
      .trim()
      .slice(0, 20);
    const accountName = String(
      primary.account_name || primary.accountName || `BAQEER/${name}`
    )
      .trim()
      .slice(0, 120);
    const reference = String(primary.reference || primary.va_reference || qvRef)
      .trim()
      .slice(0, 128);

    if (!/^\d{8,20}$/.test(accountNumber)) {
      const firstErr =
        Array.isArray(d.errors) && d.errors.length > 0
          ? String(d.errors[0].message || d.errors[0].error || d.errors[0])
          : "";
      return res.status(502).json({
        success: false,
        message:
          firstErr ||
          qvJson.message ||
          "QuivoNg response did not include a valid account_number.",
      });
    }

    await db.runTransaction(async (tx) => {
      const snap = await tx.get(walletRef);
      if (!snap.exists) {
        tx.set(walletRef, {
          userId: uid,
          userName: name,
          userEmail: email,
          balanceNgn: 0,
          totalFundedNgn: 0,
          totalSpentNgn: 0,
          currency: "NGN",
          vaStatus: "ACTIVE",
          vaBankName: bankName,
          vaAccountNumber: accountNumber,
          vaAccountName: accountName,
          vaReference: reference,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      } else {
        tx.update(walletRef, {
          vaStatus: "ACTIVE",
          vaBankName: bankName,
          vaAccountNumber: accountNumber,
          vaAccountName: accountName,
          vaReference: reference,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }

      tx.set(db.collection("notifications").doc(newId("ntf")), {
        recipientUid: uid,
        title: "Virtual Account Ready",
        message: `Your dedicated ${bankName} account ${accountNumber} is now active for instant wallet funding.`.slice(0, 300),
        type: "VIRTUAL_ACCOUNT_ASSIGNED",
        read: false,
        referenceId: uid,
        createdAt: FieldValue.serverTimestamp(),
      });
    });

    return res.json({
      success: true,
      data: { bankName, accountNumber, accountName, reference },
    });
  } catch (err) {
    console.error("[Virtual Account Error]", err.message);
    return res.status(500).json({ success: false, message: "Could not create virtual account." });
  }
});

// --- 3. SHARED ATOMIC VTU FULFILLMENT HANDLER (DATA & AIRTIME) ---
async function handleVtuFulfillment(req, res, orderType) {
  const orderId = String(req.body.orderId || "").trim();
  const network = String(req.body.network || "").trim().toUpperCase();
  const phoneNumber = normalizePhone(req.body.phoneNumber);
  const bundleId = String(req.body.bundleId || "").trim().slice(0, 64);

  if (!VALID_DOC_ID.test(orderId)) {
    return res.status(400).json({ success: false, message: "Invalid orderId." });
  }
  if (!ALLOWED_NETWORKS.has(network)) {
    return res.status(400).json({ success: false, message: "Unsupported network." });
  }
  if (!VALID_PHONE.test(phoneNumber)) {
    return res.status(400).json({ success: false, message: "Invalid Nigerian phone number." });
  }

  if (!VTU_API_BASE || !VTU_API_KEY) {
    return res.status(200).json({
      success: false,
      reference: orderId,
      message: "Order paid and queued for Admin fulfillment (live VTU provider not configured yet).",
    });
  }

  const endpointPath = orderType === "AIRTIME" ? VTU_AIRTIME_ENDPOINT_PATH : VTU_DATA_ENDPOINT_PATH;
  const vtuUrl = `${VTU_API_BASE}${endpointPath.startsWith("/") ? "" : "/"}${endpointPath}`;
  if (!isSafeHttpsUrl(vtuUrl)) {
    return res.status(500).json({ success: false, message: "VTU_API_BASE must be a valid public HTTPS URL." });
  }

  const orderRef = db.collection("data_orders").doc(orderId);
  let order;
  try {
    const snap = await orderRef.get();
    if (!snap.exists) {
      return res.status(404).json({ success: false, message: "Order not found." });
    }
    order = snap.data();
  } catch (err) {
    return res.status(500).json({ success: false, message: "Failed to load order." });
  }

  // Enforce ownership: only buyer (or Admin tier) can trigger fulfillment
  const isAdmin = req.user.role === "ADMIN" || req.user.role === "SUPER_ADMIN";
  if (order.buyerUid !== req.user.uid && !isAdmin) {
    return res.status(403).json({ success: false, message: "Not authorized for this order." });
  }
  if (order.status === "COMPLETED") {
    return res.json({
      success: true,
      reference: order.gatewayReference || orderId,
      message: "Order already delivered.",
    });
  }
  if (order.status !== "PENDING") {
    return res.status(409).json({ success: false, message: "Order is not pending." });
  }
  if (order.paymentMethod !== "WALLET") {
    return res.status(402).json({ success: false, message: "Order has not been paid from wallet." });
  }

  // Trust authoritative amount recorded on the Firestore order document (not client payload)
  const amountNgn = Number(order.priceNgn || 0);
  if (!Number.isFinite(amountNgn) || amountNgn <= 0) {
    return res.status(400).json({ success: false, message: "Order amount is invalid." });
  }

  try {
    const resolvedNetwork = VTU_NETWORK_ID_MAP[network] ?? network;
    const resolvedPlanId = VTU_DATA_PLAN_MAP[order.bundleId || bundleId] ?? (order.bundleId || bundleId);
    const authHeaderValue =
      VTU_AUTH_SCHEME.toLowerCase() === "token" ? `Token ${VTU_API_KEY}` : `Bearer ${VTU_API_KEY}`;

    const vendPayload =
      orderType === "AIRTIME"
        ? { reference: orderId, network: resolvedNetwork, phoneNumber, amount: amountNgn }
        : {
            reference: orderId,
            network: resolvedNetwork,
            phoneNumber,
            bundleId: resolvedPlanId,
            plan: resolvedPlanId,
            amount: amountNgn,
          };

    const vtuRes = await fetch(vtuUrl, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
        Authorization: authHeaderValue,
      },
      body: JSON.stringify(vendPayload),
    });

    const vtuJson = await vtuRes.json().catch(() => ({}));
    const delivered =
      vtuRes.ok &&
      vtuJson.success !== false &&
      !String(vtuJson.status || "").toLowerCase().includes("fail");
    const ref = String(
      vtuJson.reference || (vtuJson.data && vtuJson.data.reference) || orderId
    ).slice(0, 128);
    const providerMessage = String(
      vtuJson.message || (delivered ? "Delivered successfully." : "VTU provider declined order.")
    ).slice(0, 240);

    await db.runTransaction(async (tx) => {
      const freshOrder = await tx.get(orderRef);
      if (!freshOrder.exists || freshOrder.data().status !== "PENDING") return;

      if (delivered) {
        tx.update(orderRef, {
          status: "COMPLETED",
          gatewayReference: ref,
          adminNote: `Auto-delivered via VTU (${ref})`.slice(0, 300),
          processedByUid: "SYSTEM_VTU",
          processedByName: "Live VTU Server",
          processedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        tx.set(db.collection("notifications").doc(newId("ntf")), {
          recipientUid: order.buyerUid,
          title: `${network} ${orderType === "AIRTIME" ? "Airtime" : "Data"} Delivered`,
          message: `${order.bundleLabel} sent to ${phoneNumber}. Ref: ${ref}`.slice(0, 300),
          type: "DATA_ORDER_UPDATED",
          read: false,
          referenceId: orderId,
          createdAt: FieldValue.serverTimestamp(),
        });
      } else {
        // Automatic wallet refund on confirmed VTU failure
        const walletRef = db.collection("wallets").doc(order.buyerUid);
        const wSnap = await tx.get(walletRef);
        tx.update(orderRef, {
          status: "REJECTED",
          gatewayReference: ref,
          adminNote: `VTU failed & refunded: ${providerMessage}`.slice(0, 300),
          processedByUid: "SYSTEM_VTU",
          processedByName: "Live VTU Server",
          processedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        if (wSnap.exists) {
          const before = Number(wSnap.data().balanceNgn || 0);
          const after = before + amountNgn;
          tx.update(walletRef, {
            balanceNgn: after,
            updatedAt: FieldValue.serverTimestamp(),
          });
          tx.set(db.collection("wallet_transactions").doc(newId("tx")), {
            userId: order.buyerUid,
            userName: String(order.buyerName || "User").slice(0, 80),
            type: "REFUND",
            direction: "CREDIT",
            amountNgn,
            balanceBeforeNgn: before,
            balanceAfterNgn: after,
            reference: orderId,
            description: `Auto-refund for failed ${order.bundleLabel} (${providerMessage})`.slice(0, 300),
            status: "COMPLETED",
            actorUid: "SYSTEM_VTU",
            createdAt: FieldValue.serverTimestamp(),
          });
        }
        tx.set(db.collection("notifications").doc(newId("ntf")), {
          recipientUid: order.buyerUid,
          title: "Order Failed — Refunded",
          message: `${order.bundleLabel} failed. ₦${amountNgn.toLocaleString("en-NG")} refunded to your wallet.`.slice(0, 300),
          type: "DATA_ORDER_UPDATED",
          read: false,
          referenceId: orderId,
          createdAt: FieldValue.serverTimestamp(),
        });
      }
    });

    return res.status(delivered ? 200 : 502).json({
      success: delivered,
      reference: ref,
      message: providerMessage,
    });
  } catch (err) {
    console.error("[VTU Error]", err.message);
    return res.status(502).json({
      success: false,
      reference: orderId,
      message: "Live VTU connection error; order remains pending for retry.",
    });
  }
}

app.post("/vtu/data", requireActiveUser, (req, res) =>
  handleVtuFulfillment(req, res, "DATA")
);

app.post("/vtu/airtime", requireActiveUser, (req, res) =>
  handleVtuFulfillment(req, res, "AIRTIME")
);

// --- 4. INSTANT ATOMIC WIFI VOUCHER PURCHASE FROM WALLET ---
app.post("/vouchers/purchase", requireActiveUser, async (req, res) => {
  const planId = String(req.body.planId || "").trim();
  const quantity = Math.floor(Number(req.body.quantity || 0));

  if (!VALID_DOC_ID.test(planId)) {
    return res.status(400).json({ success: false, message: "Invalid planId." });
  }
  if (!Number.isInteger(quantity) || quantity < 1 || quantity > 50) {
    return res.status(400).json({ success: false, message: "Quantity must be between 1 and 50." });
  }

  const uid = req.user.uid;
  const userName = String(req.user.displayName || "User").slice(0, 80);
  const userEmail = String(req.user.email || "").slice(0, 160);
  const dateKey = new Date().toISOString().slice(0, 10);

  const planRef = db.collection("voucher_plans").doc(planId);
  const walletRef = db.collection("wallets").doc(uid);
  const userRef = db.collection("users").doc(uid);

  try {
    const outcome = await db.runTransaction(async (tx) => {
      const planSnap = await tx.get(planRef);
      if (!planSnap.exists || planSnap.data().active === false) {
        return { errorStatus: 404, message: "Selected WiFi voucher plan is not available." };
      }
      const plan = planSnap.data();
      const unitPrice = Math.round(Number(plan.unitPrice || 0));
      if (!Number.isFinite(unitPrice) || unitPrice <= 0) {
        return { errorStatus: 400, message: "Voucher plan price is not configured." };
      }
      const totalPriceNgn = unitPrice * quantity;

      const walletSnap = await tx.get(walletRef);
      const balanceBefore = walletSnap.exists ? Number(walletSnap.data().balanceNgn || 0) : 0;
      const spentBefore = walletSnap.exists ? Number(walletSnap.data().totalSpentNgn || 0) : 0;
      if (!walletSnap.exists || balanceBefore < totalPriceNgn) {
        return {
          errorStatus: 402,
          message: `Insufficient wallet balance (₦${balanceBefore.toLocaleString("en-NG")} available, ₦${totalPriceNgn.toLocaleString("en-NG")} needed).`,
        };
      }

      const availQuery = db
        .collection("vouchers")
        .where("planId", "==", planId)
        .where("status", "==", "AVAILABLE")
        .limit(quantity);
      const availSnap = await tx.get(availQuery);

      if (availSnap.size < quantity) {
        return {
          errorStatus: 409,
          message: `Insufficient voucher stock (${availSnap.size} available, ${quantity} requested). No money was deducted.`,
        };
      }

      const userSnap = await tx.get(userRef);
      const prevAssigned = userSnap.exists ? Number(userSnap.data().totalAssigned || 0) : 0;

      const requestId = newId("req");
      const txId = newId("tx");
      const balanceAfter = balanceBefore - totalPriceNgn;
      const assignedVouchers = [];

      tx.update(walletRef, {
        balanceNgn: balanceAfter,
        totalSpentNgn: spentBefore + totalPriceNgn,
        updatedAt: FieldValue.serverTimestamp(),
      });

      availSnap.docs.forEach((docSnap) => {
        const v = docSnap.data();
        tx.update(docSnap.ref, {
          status: "ASSIGNED",
          assignedToAgentId: uid,
          assignedToAgentName: userName,
          assignedRequestId: requestId,
          assignedDateKey: dateKey,
          assignedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
        assignedVouchers.push({
          id: docSnap.id,
          code: String(v.code || ""),
          planName: String(plan.name || v.planName || ""),
          durationHours: Number(plan.durationHours || v.durationHours || 24),
        });
      });

      tx.update(planRef, {
        availableCount: Math.max(0, Number(plan.availableCount || 0) - quantity),
        assignedCount: Number(plan.assignedCount || 0) + quantity,
        updatedAt: FieldValue.serverTimestamp(),
      });

      if (userSnap.exists) {
        tx.update(userRef, {
          totalAssigned: prevAssigned + quantity,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }

      tx.set(db.collection("voucher_requests").doc(requestId), {
        agentId: uid,
        agentName: userName,
        agentEmail: userEmail,
        planId,
        planName: String(plan.name || ""),
        durationHours: Number(plan.durationHours || 24),
        quantityRequested: quantity,
        quantityAssigned: quantity,
        status: "APPROVED",
        note: "Instant purchase via Wallet balance",
        adminNote: `Auto-fulfilled from wallet (₦${totalPriceNgn.toLocaleString("en-NG")})`.slice(0, 300),
        reviewedByUid: "SYSTEM_WALLET",
        reviewedByName: "Instant Wallet Checkout",
        reviewedAt: FieldValue.serverTimestamp(),
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });

      tx.set(db.collection("wallet_transactions").doc(txId), {
        userId: uid,
        userName,
        type: "VOUCHER_PURCHASE",
        direction: "DEBIT",
        amountNgn: totalPriceNgn,
        balanceBeforeNgn: balanceBefore,
        balanceAfterNgn: balanceAfter,
        reference: requestId,
        description: `Instant ${quantity}x ${plan.name} WiFi Voucher`.slice(0, 300),
        status: "COMPLETED",
        actorUid: uid,
        createdAt: FieldValue.serverTimestamp(),
      });

      tx.set(db.collection("voucher_events").doc(newId("evt")), {
        planId,
        planName: String(plan.name || ""),
        eventType: "REQUEST_APPROVED",
        actorUid: "SYSTEM_WALLET",
        actorName: "Instant Wallet Checkout",
        actorRole: "SYSTEM",
        agentId: uid,
        agentName: userName,
        requestId,
        quantity,
        dateKey,
        details: `Auto-assigned ${quantity}x ${plan.name} voucher(s) paid from wallet (₦${totalPriceNgn})`.slice(0, 300),
        createdAt: FieldValue.serverTimestamp(),
      });

      tx.set(db.collection("notifications").doc(newId("ntf")), {
        recipientUid: uid,
        title: "WiFi Voucher Delivered",
        message: `${quantity}x ${plan.name} delivered instantly! ₦${totalPriceNgn.toLocaleString("en-NG")} deducted from your wallet.`.slice(0, 300),
        type: "REQUEST_APPROVED",
        read: false,
        referenceId: requestId,
        createdAt: FieldValue.serverTimestamp(),
      });

      tx.set(db.collection("audit_logs").doc(newId("log")), {
        actorUid: uid,
        actorName: userName,
        actorRole: req.user.role,
        action: "INSTANT_VOUCHER_PURCHASE",
        targetType: "VOUCHER_REQUEST",
        targetId: requestId,
        details: `Auto-delivered ${quantity}x ${plan.name} for ₦${totalPriceNgn} from wallet`.slice(0, 400),
        createdAt: FieldValue.serverTimestamp(),
      });

      return {
        errorStatus: 0,
        requestId,
        totalPriceNgn,
        balanceAfterNgn: balanceAfter,
        vouchers: assignedVouchers,
      };
    });

    if (outcome.errorStatus) {
      return res.status(outcome.errorStatus).json({
        success: false,
        message: outcome.message,
      });
    }

    return res.json({
      success: true,
      requestId: outcome.requestId,
      totalPriceNgn: outcome.totalPriceNgn,
      balanceAfterNgn: outcome.balanceAfterNgn,
      vouchers: outcome.vouchers,
      message: `${quantity} voucher(s) delivered instantly!`,
    });
  } catch (err) {
    console.error("[Voucher Purchase Error]", err.message);
    return res.status(500).json({ success: false, message: "Could not complete voucher purchase." });
  }
});

// --- ERROR HANDLER ---
app.use((err, _req, res, _next) => {
  if (err && err.message === "Origin not allowed by CORS policy") {
    return res.status(403).json({ success: false, message: err.message });
  }
  return res.status(500).json({ success: false, message: "Internal server error." });
});

app.listen(PORT, () => {
  console.log(`Baqeer SmartX Payments Backend running on port ${PORT}`);
});
