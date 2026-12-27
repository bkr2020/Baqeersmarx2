const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "super_admin_1";
const ADMIN_UID = "admin_1";
const AGENT_A_UID = "agent_a";
const AGENT_B_UID = "agent_b";
const PENDING_UID = "pending_user";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

async function seedBaseFixtures() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const t = pastDate(60000);
    await db.collection("users").doc(SUPER_ADMIN_UID).set({
      userId: SUPER_ADMIN_UID,
      email: "bkrlawal4@gmail.com",
      displayName: "Super Admin",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "admin@baqeer.com",
      displayName: "Ops Admin",
      role: "ADMIN",
      status: "ACTIVE",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      email: "agenta@baqeer.com",
      displayName: "Agent Alpha",
      role: "AGENT",
      status: "ACTIVE",
      totalAssigned: 1,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("users").doc(AGENT_B_UID).set({
      userId: AGENT_B_UID,
      email: "agentb@baqeer.com",
      displayName: "Agent Beta",
      role: "AGENT",
      status: "ACTIVE",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("voucher_plans").doc("plan_14h").set({
      planCode: "14H",
      name: "14 Hours",
      durationHours: 14,
      unitPrice: 2.0,
      currency: "USD",
      description: "14 hour hotspot access",
      active: true,
      availableCount: 2,
      assignedCount: 1,
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("vouchers").doc("v_AVAIL01").set({
      code: "AVAIL01",
      planId: "plan_14h",
      planName: "14 Hours",
      durationHours: 14,
      uploadBatchId: "batch_1",
      status: "AVAILABLE",
      assignedToAgentId: "",
      assignedToAgentName: "",
      assignedRequestId: "",
      assignedDateKey: "",
      createdAt: t,
      updatedAt: t,
    });
    await db.collection("vouchers").doc("v_AGENT_A_01").set({
      code: "AGENTA01",
      planId: "plan_14h",
      planName: "14 Hours",
      durationHours: 14,
      uploadBatchId: "batch_1",
      status: "ASSIGNED",
      assignedToAgentId: AGENT_A_UID,
      assignedToAgentName: "Agent Alpha",
      assignedRequestId: "req_done",
      assignedDateKey: "2026-12-26",
      assignedAt: t,
      createdAt: t,
      updatedAt: t,
    });
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedBaseFixtures();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.collection("voucher_plans").get());
  await assertFails(unauth.collection("vouchers").get());
  await assertFails(unauth.collection("voucher_requests").get());
  await assertFails(unauth.collection("audit_logs").get());
});

test("Bootstrapped Super Admin requires verified email to self-register SUPER_ADMIN", async () => {
  const spoofed = testEnv
    .authenticatedContext("spoof_uid", {
      email: "bkrlawal4@gmail.com",
      email_verified: false,
    })
    .firestore();
  const t = pastDate();
  await assertFails(
    spoofed.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      email: "bkrlawal4@gmail.com",
      displayName: "Spoofer",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  const realSuper = testEnv
    .authenticatedContext("real_super", {
      email: "bkrlawal4@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    realSuper.collection("users").doc("real_super").set({
      userId: "real_super",
      email: "bkrlawal4@gmail.com",
      displayName: "Baqeer Owner",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Agent self-registration blocks privilege escalation", async () => {
  const t = pastDate();
  const userDb = testEnv
    .authenticatedContext(PENDING_UID, {
      email: "newagent@baqeer.com",
      email_verified: true,
    })
    .firestore();

  // Cannot self-assign ADMIN or ACTIVE
  await assertFails(
    userDb.collection("users").doc(PENDING_UID).set({
      userId: PENDING_UID,
      email: "newagent@baqeer.com",
      displayName: "Sneaky Agent",
      role: "ADMIN",
      status: "ACTIVE",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Can register as AGENT + PENDING
  await assertSucceeds(
    userDb.collection("users").doc(PENDING_UID).set({
      userId: PENDING_UID,
      email: "newagent@baqeer.com",
      displayName: "New Agent",
      role: "AGENT",
      status: "PENDING",
      totalAssigned: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Cannot escalate own role/status afterwards
  await assertFails(
    userDb.collection("users").doc(PENDING_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );
});

test("Agents cannot access other Agents' data or unassigned vouchers", async () => {
  await seedBaseFixtures();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();

  // Agent B cannot read Agent A profile, voucher, or unfiltered voucher list
  await assertFails(agentB.collection("users").doc(AGENT_A_UID).get());
  await assertFails(agentB.collection("users").get());
  await assertFails(agentB.collection("vouchers").doc("v_AGENT_A_01").get());
  await assertFails(agentB.collection("vouchers").doc("v_AVAIL01").get());
  await assertFails(agentB.collection("vouchers").get());
  await assertFails(agentB.collection("audit_logs").get());
  await assertFails(agentB.collection("uploads").get());

  // Agent A can query own vouchers and mark WORKING/NOT_WORKING
  await assertSucceeds(
    agentA.collection("vouchers").where("assignedToAgentId", "==", AGENT_A_UID).get()
  );
  await assertSucceeds(
    agentA.collection("vouchers").doc("v_AGENT_A_01").update({
      status: "NOT_WORKING",
      issueNote: "Code expired prematurely",
      updatedAt: pastDate(1000),
    })
  );

  // Agent A cannot reassign voucher or spoof another agent
  await assertFails(
    agentA.collection("vouchers").doc("v_AGENT_A_01").update({
      assignedToAgentId: AGENT_B_UID,
      updatedAt: pastDate(1000),
    })
  );
});

test("Strict approval workflow: Agent submits PENDING, Admin approves once, terminal state locked", async () => {
  await seedBaseFixtures();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(10000);

  // Agent A cannot create pre-approved request
  await assertFails(
    agentA.collection("voucher_requests").doc("req_bad").set({
      agentId: AGENT_A_UID,
      agentName: "Agent Alpha",
      agentEmail: "agenta@baqeer.com",
      planId: "plan_14h",
      planName: "14 Hours",
      durationHours: 14,
      quantityRequested: 1,
      quantityAssigned: 1,
      status: "APPROVED",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid PENDING request
  await assertSucceeds(
    agentA.collection("voucher_requests").doc("req_1").set({
      agentId: AGENT_A_UID,
      agentName: "Agent Alpha",
      agentEmail: "agenta@baqeer.com",
      planId: "plan_14h",
      planName: "14 Hours",
      durationHours: 14,
      quantityRequested: 1,
      quantityAssigned: 0,
      status: "PENDING",
      note: "Need stock for weekend",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Agent B cannot see Agent A's request
  await assertFails(agentB.collection("voucher_requests").doc("req_1").get());
  await assertFails(agentB.collection("voucher_requests").get());

  // Agent A cannot self-approve
  await assertFails(
    agentA.collection("voucher_requests").doc("req_1").update({
      status: "APPROVED",
      quantityAssigned: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Admin cannot partially assign
  await assertFails(
    admin.collection("voucher_requests").doc("req_1").update({
      status: "APPROVED",
      quantityAssigned: 0,
      reviewedByUid: ADMIN_UID,
      reviewedByName: "Ops Admin",
      reviewedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves with exact requested quantity
  await assertSucceeds(
    admin.collection("voucher_requests").doc("req_1").update({
      status: "APPROVED",
      quantityAssigned: 1,
      adminNote: "Approved",
      reviewedByUid: ADMIN_UID,
      reviewedByName: "Ops Admin",
      reviewedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Admin assigns available voucher
  await assertSucceeds(
    admin.collection("vouchers").doc("v_AVAIL01").update({
      status: "ASSIGNED",
      assignedToAgentId: AGENT_A_UID,
      assignedToAgentName: "Agent Alpha",
      assignedRequestId: "req_1",
      assignedDateKey: "2026-12-26",
      assignedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Prevent duplicate reassignment to another agent
  await assertFails(
    admin.collection("vouchers").doc("v_AVAIL01").update({
      status: "ASSIGNED",
      assignedToAgentId: AGENT_B_UID,
      assignedToAgentName: "Agent Beta",
      assignedRequestId: "req_2",
      assignedDateKey: "2026-12-26",
      assignedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Terminal state locking: cannot modify approved request again
  await assertFails(
    admin.collection("voucher_requests").doc("req_1").update({
      status: "REJECTED",
      quantityAssigned: 0,
      reviewedByUid: ADMIN_UID,
      reviewedByName: "Ops Admin",
      reviewedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Audit logs and voucher events are immutable; future timestamps rejected", async () => {
  await seedBaseFixtures();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const future = new Date(Date.now() + 60000);

  await assertFails(
    admin.collection("audit_logs").doc("log_future").set({
      actorUid: ADMIN_UID,
      actorName: "Ops Admin",
      actorRole: "ADMIN",
      action: "TEST",
      targetType: "SYSTEM",
      targetId: "sys",
      details: "tampered time",
      createdAt: future,
    })
  );

  await assertSucceeds(
    admin.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorName: "Ops Admin",
      actorRole: "ADMIN",
      action: "UPLOAD_BATCH",
      targetType: "UPLOAD",
      targetId: "batch_1",
      details: "Uploaded 10 vouchers",
      createdAt: pastDate(1000),
    })
  );

  await assertFails(
    admin.collection("audit_logs").doc("log_1").update({ details: "tampered" })
  );
  await assertFails(admin.collection("audit_logs").doc("log_1").delete());
});

test("Mobile data orders: active user creates PENDING, cross-user denied, Admin completes once", async () => {
  await seedBaseFixtures();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(10000);

  // Unauthenticated denied
  await assertFails(unauth.collection("data_orders").get());

  // Cannot create pre-completed order
  await assertFails(
    agentA.collection("data_orders").doc("data_bad").set({
      buyerUid: AGENT_A_UID,
      buyerName: "Agent Alpha",
      buyerEmail: "agenta@baqeer.com",
      network: "MTN",
      phoneNumber: "08031234567",
      bundleId: "mtn_1gb",
      bundleLabel: "MTN 1GB SME",
      dataSize: "1GB",
      validity: "30 Days",
      priceNgn: 350,
      status: "COMPLETED",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid PENDING orders across MTN / Airtel / Glo / 9mobile
  await assertSucceeds(
    agentA.collection("data_orders").doc("data_1").set({
      buyerUid: AGENT_A_UID,
      buyerName: "Agent Alpha",
      buyerEmail: "agenta@baqeer.com",
      network: "9MOBILE",
      phoneNumber: "08091234567",
      bundleId: "9mob_2gb",
      bundleLabel: "9mobile 2GB CG",
      dataSize: "2GB",
      validity: "30 Days",
      priceNgn: 640,
      status: "PENDING",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Agent can notify ADMIN_TEAM of DATA_ORDER_SUBMITTED
  await assertSucceeds(
    agentA.collection("notifications").doc("ntf_data_1").set({
      recipientUid: "ADMIN_TEAM",
      title: "New 9mobile Data Order",
      message: "Agent Alpha ordered 9mobile 2GB CG",
      type: "DATA_ORDER_SUBMITTED",
      read: false,
      referenceId: "data_1",
      createdAt: t,
    })
  );

  // Agent B cannot read Agent A's order or list all orders
  await assertFails(agentB.collection("data_orders").doc("data_1").get());
  await assertFails(agentB.collection("data_orders").get());

  // Agent A can query own orders
  await assertSucceeds(
    agentA.collection("data_orders").where("buyerUid", "==", AGENT_A_UID).get()
  );

  // Agent A cannot self-complete
  await assertFails(
    agentA.collection("data_orders").doc("data_1").update({
      status: "COMPLETED",
      processedByUid: AGENT_A_UID,
      processedByName: "Agent Alpha",
      processedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list and complete PENDING order
  await assertSucceeds(admin.collection("data_orders").get());
  await assertSucceeds(
    admin.collection("data_orders").doc("data_1").update({
      status: "COMPLETED",
      adminNote: "VTU Ref #12345",
      processedByUid: ADMIN_UID,
      processedByName: "Ops Admin",
      processedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: cannot reject after completed
  await assertFails(
    admin.collection("data_orders").doc("data_1").update({
      status: "REJECTED",
      adminNote: "Late change",
      processedByUid: ADMIN_UID,
      processedByName: "Ops Admin",
      processedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Cannot delete
  await assertFails(admin.collection("data_orders").doc("data_1").delete());
});

test("Wallets & immutable ledger: zero self-credit, owner debit-only, Admin credit & VA assign, refund", async () => {
  await seedBaseFixtures();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(10000);

  // Unauthenticated denied
  await assertFails(unauth.collection("wallets").get());
  await assertFails(unauth.collection("wallet_transactions").get());

  // Owner cannot initialize wallet with non-zero balance
  await assertFails(
    agentA.collection("wallets").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      userEmail: "agenta@baqeer.com",
      balanceNgn: 5000,
      totalFundedNgn: 5000,
      totalSpentNgn: 0,
      currency: "NGN",
      vaStatus: "NONE",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Owner cannot initialize wallet with self-assigned virtual account number
  await assertFails(
    agentA.collection("wallets").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      userEmail: "agenta@baqeer.com",
      balanceNgn: 0,
      totalFundedNgn: 0,
      totalSpentNgn: 0,
      currency: "NGN",
      vaStatus: "NONE",
      vaAccountNumber: "9012345678",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Valid zero-balance wallet creation by owner
  await assertSucceeds(
    agentA.collection("wallets").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      userEmail: "agenta@baqeer.com",
      balanceNgn: 0,
      totalFundedNgn: 0,
      totalSpentNgn: 0,
      currency: "NGN",
      vaStatus: "NONE",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Cross-user read denied
  await assertFails(agentB.collection("wallets").doc(AGENT_A_UID).get());
  await assertFails(agentB.collection("wallets").get());

  // Owner can request virtual account (NONE -> REQUESTED)
  await assertSucceeds(
    agentA.collection("wallets").doc(AGENT_A_UID).update({
      vaStatus: "REQUESTED",
      updatedAt: pastDate(8000),
    })
  );

  // Owner cannot self-credit or self-activate virtual account
  await assertFails(
    agentA.collection("wallets").doc(AGENT_A_UID).update({
      balanceNgn: 10000,
      totalFundedNgn: 10000,
      updatedAt: pastDate(7000),
    })
  );
  await assertFails(
    agentA.collection("wallets").doc(AGENT_A_UID).update({
      vaStatus: "ACTIVE",
      vaAccountNumber: "9999999999",
      vaBankName: "Fake Bank",
      updatedAt: pastDate(7000),
    })
  );

  // Owner cannot create CREDIT/DEPOSIT transaction directly
  await assertFails(
    agentA.collection("wallet_transactions").doc("tx_fake_credit").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "DEPOSIT",
      direction: "CREDIT",
      amountNgn: 5000,
      balanceBeforeNgn: 0,
      balanceAfterNgn: 5000,
      reference: "FAKE-123",
      description: "Spoofed deposit",
      status: "COMPLETED",
      actorUid: AGENT_A_UID,
      createdAt: pastDate(7000),
    })
  );

  // Admin can assign virtual account and credit a verified deposit
  await assertSucceeds(
    admin.collection("wallets").doc(AGENT_A_UID).update({
      vaStatus: "ACTIVE",
      vaBankName: "Wema Bank",
      vaAccountNumber: "8123456789",
      vaAccountName: "BAQEER/AGENT ALPHA",
      vaReference: "QV-VA-001",
      updatedAt: pastDate(6000),
    })
  );
  await assertSucceeds(
    admin.collection("wallets").doc(AGENT_A_UID).update({
      balanceNgn: 5000,
      totalFundedNgn: 5000,
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    admin.collection("wallet_transactions").doc("tx_dep_1").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "DEPOSIT",
      direction: "CREDIT",
      amountNgn: 5000,
      balanceBeforeNgn: 0,
      balanceAfterNgn: 5000,
      reference: "QV-DEP-001",
      description: "Confirmed bank transfer deposit",
      status: "COMPLETED",
      actorUid: ADMIN_UID,
      createdAt: pastDate(5000),
    })
  );

  // Owner strictly debits wallet for airtime purchase and creates matching ledger + order
  await assertSucceeds(
    agentA.collection("wallets").doc(AGENT_A_UID).update({
      balanceNgn: 4500,
      totalSpentNgn: 500,
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    agentA.collection("wallet_transactions").doc("tx_airtime_1").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "AIRTIME_PURCHASE",
      direction: "DEBIT",
      amountNgn: 500,
      balanceBeforeNgn: 5000,
      balanceAfterNgn: 4500,
      reference: "AIR-001",
      description: "MTN ₦500 Airtime for 08031234567",
      status: "COMPLETED",
      actorUid: AGENT_A_UID,
      createdAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    agentA.collection("data_orders").doc("airtime_1").set({
      buyerUid: AGENT_A_UID,
      buyerName: "Agent Alpha",
      buyerEmail: "agenta@baqeer.com",
      network: "MTN",
      phoneNumber: "08031234567",
      bundleId: "mtn_airtime_500",
      bundleLabel: "MTN ₦500 Airtime",
      dataSize: "₦500",
      validity: "Instant VTU",
      priceNgn: 500,
      orderType: "AIRTIME",
      paymentMethod: "WALLET",
      gatewayReference: "AIR-001",
      status: "PENDING",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Debit mismatch (totalSpentNgn doesn't match delta) fails
  await assertFails(
    agentA.collection("wallets").doc(AGENT_A_UID).update({
      balanceNgn: 4000,
      totalSpentNgn: 500,
      updatedAt: pastDate(3000),
    })
  );

  // Owner cannot create debit transaction with tampered math
  await assertFails(
    agentA.collection("wallet_transactions").doc("tx_bad_math").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "DATA_PURCHASE",
      direction: "DEBIT",
      amountNgn: 500,
      balanceBeforeNgn: 4500,
      balanceAfterNgn: 4400,
      reference: "BAD-001",
      description: "Tampered math",
      status: "COMPLETED",
      actorUid: AGENT_A_UID,
      createdAt: pastDate(3000),
    })
  );

  // Cross-user transaction read denied
  await assertFails(agentB.collection("wallet_transactions").doc("tx_dep_1").get());
  await assertFails(agentB.collection("wallet_transactions").get());

  // Owner can query own transactions
  await assertSucceeds(
    agentA.collection("wallet_transactions").where("userId", "==", AGENT_A_UID).get()
  );

  // Owner can record valid VOUCHER_PURCHASE debit with matching math
  await assertSucceeds(
    agentA.collection("wallet_transactions").doc("tx_vch_buy_1").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "VOUCHER_PURCHASE",
      direction: "DEBIT",
      amountNgn: 500,
      balanceBeforeNgn: 4500,
      balanceAfterNgn: 4000,
      reference: "req_instant_1",
      description: "Instant 1x 14 Hours WiFi Voucher",
      status: "COMPLETED",
      actorUid: AGENT_A_UID,
      createdAt: pastDate(2500),
    })
  );

  // Admin can refund rejected order
  await assertSucceeds(
    admin.collection("wallets").doc(AGENT_A_UID).update({
      balanceNgn: 5000,
      totalSpentNgn: 0,
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    admin.collection("wallet_transactions").doc("tx_refund_1").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "REFUND",
      direction: "CREDIT",
      amountNgn: 500,
      balanceBeforeNgn: 4500,
      balanceAfterNgn: 5000,
      reference: "REF-AIR-001",
      description: "Refund for rejected MTN airtime order",
      status: "COMPLETED",
      actorUid: ADMIN_UID,
      createdAt: pastDate(2000),
    })
  );

  // Wallet & ledger are strictly immutable / non-deletable
  await assertFails(admin.collection("wallets").doc(AGENT_A_UID).delete());
  await assertFails(
    admin.collection("wallet_transactions").doc("tx_dep_1").update({ amountNgn: 1 })
  );
  await assertFails(
    admin.collection("wallet_transactions").doc("tx_dep_1").delete()
  );
});


