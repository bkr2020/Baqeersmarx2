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

test("Commerce Ecosystem: storefront checkout, RBAC isolation, debts, sellers, journal & China imports", async () => {
  await seedBaseFixtures();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(10000);

  // Unauthenticated denied across commerce collections
  await assertFails(unauth.collection("shop_products").get());
  await assertFails(unauth.collection("shop_orders").get());
  await assertFails(unauth.collection("shop_journal").get());
  await assertFails(unauth.collection("shop_debts").get());
  await assertFails(unauth.collection("shop_imports").get());

  // Admin creates product; unapproved agent cannot create product
  const productData = {
    sku: "OUD-001",
    name: "Oud Noir Royal Perfume",
    description: "Luxury traditional fragrance 50ml",
    category: "FRAGRANCES",
    variantLabel: "50ml Bottle",
    costPriceNgn: 8000,
    wholesalePriceNgn: 12000,
    retailPriceNgn: 15000,
    discountPriceNgn: 0,
    stockQty: 10,
    lowStockThreshold: 3,
    branchId: "MAIN",
    sellerUid: "BAQEER",
    sellerName: "Baqeer SmartX",
    featured: true,
    active: true,
    createdAt: t,
    updatedAt: t,
  };
  await assertFails(agentA.collection("shop_products").doc("prd_bad").set(productData));
  await assertSucceeds(admin.collection("shop_products").doc("prd_1").set(productData));

  // Signed-in agent can read catalog and strictly decrement stockQty during checkout
  await assertSucceeds(agentA.collection("shop_products").get());
  await assertSucceeds(
    agentA.collection("shop_products").doc("prd_1").update({
      stockQty: 9,
      updatedAt: pastDate(8000),
    })
  );
  // Buyer cannot increase stock or change retail price
  await assertFails(
    agentA.collection("shop_products").doc("prd_1").update({
      stockQty: 99,
      updatedAt: pastDate(7000),
    })
  );
  await assertFails(
    agentA.collection("shop_products").doc("prd_1").update({
      retailPriceNgn: 100,
      updatedAt: pastDate(7000),
    })
  );

  // Storefront order placement, wallet SHOP_PURCHASE tx, SALES journal, customer upsert, delivery
  await assertSucceeds(
    agentA.collection("shop_orders").doc("ord_1").set({
      orderNumber: "BSX-270101-ABCDE",
      channel: "STOREFRONT",
      buyerUid: AGENT_A_UID,
      buyerName: "Agent Alpha",
      buyerPhone: "08031234567",
      deliveryAddress: "Kano Municipal",
      itemsSummary: "1x Oud Noir Royal Perfume",
      itemCount: 1,
      subtotalNgn: 15000,
      discountNgn: 0,
      deliveryFeeNgn: 1500,
      totalNgn: 16500,
      totalCostNgn: 8000,
      couponCode: "",
      paymentMethod: "WALLET",
      branchId: "MAIN",
      status: "PAID",
      timelineNote: "Order placed",
      sellerCommissionNgn: 0,
      handledByUid: AGENT_A_UID,
      handledByName: "Agent Alpha",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    agentA.collection("wallet_transactions").doc("tx_shop_1").set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      type: "SHOP_PURCHASE",
      direction: "DEBIT",
      amountNgn: 16500,
      balanceBeforeNgn: 20000,
      balanceAfterNgn: 3500,
      reference: "BSX-270101-ABCDE",
      description: "SmartX Market order",
      status: "COMPLETED",
      actorUid: AGENT_A_UID,
      createdAt: t,
    })
  );
  await assertSucceeds(
    agentA.collection("shop_journal").doc("jrn_sale_1").set({
      reference: "BSX-270101-ABCDE",
      description: "Sale BSX-270101-ABCDE",
      debitAccount: "Customer Wallet Liability",
      creditAccount: "Sales Revenue",
      amountNgn: 16500,
      category: "SALES",
      actorUid: AGENT_A_UID,
      actorName: "Agent Alpha",
      createdAt: t,
    })
  );
  await assertSucceeds(
    agentA.collection("shop_customers").doc(AGENT_A_UID).set({
      customerUid: AGENT_A_UID,
      name: "Agent Alpha",
      phone: "08031234567",
      email: "agenta@baqeer.com",
      segment: "NEW",
      totalSpendNgn: 16500,
      orderCount: 1,
      notes: "",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    agentA.collection("shop_deliveries").doc("dlv_1").set({
      orderId: "ord_1",
      orderNumber: "BSX-270101-ABCDE",
      buyerUid: AGENT_A_UID,
      customerName: "Agent Alpha",
      zone: "Standard",
      address: "Kano Municipal",
      feeNgn: 1500,
      riderName: "",
      riderPhone: "",
      status: "PENDING",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Cross-user isolation & admin-only financial/procurement ledgers
  await assertFails(agentB.collection("shop_orders").doc("ord_1").get());
  await assertFails(agentB.collection("shop_orders").get());
  await assertFails(agentA.collection("shop_journal").get());
  await assertFails(agentA.collection("shop_debts").get());
  await assertFails(agentA.collection("shop_imports").get());
  await assertFails(agentA.collection("shop_customers").get());
  await assertSucceeds(agentA.collection("shop_orders").where("buyerUid", "==", AGENT_A_UID).get());

  // Journal is immutable
  await assertFails(admin.collection("shop_journal").doc("jrn_sale_1").update({ amountNgn: 1 }));
  await assertFails(admin.collection("shop_journal").doc("jrn_sale_1").delete());

  // Debt math invariant enforced
  await assertFails(
    admin.collection("shop_debts").doc("dbt_bad").set({
      partyType: "CUSTOMER",
      partyName: "Bad Math",
      totalAmountNgn: 10000,
      paidAmountNgn: 2000,
      remainingNgn: 9999,
      status: "PARTIAL",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    admin.collection("shop_debts").doc("dbt_1").set({
      partyType: "CUSTOMER",
      partyName: "Musa Bello",
      partyPhone: "08030000000",
      description: "Credit jewelry set",
      totalAmountNgn: 50000,
      paidAmountNgn: 0,
      remainingNgn: 50000,
      dueDateKey: "2027-02-01",
      status: "OPEN",
      actorUid: ADMIN_UID,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    admin.collection("shop_debts").doc("dbt_1").update({
      paidAmountNgn: 20000,
      remainingNgn: 30000,
      status: "PARTIAL",
      updatedAt: pastDate(5000),
    })
  );

  // Seller self-approval blocked; Admin approves
  await assertFails(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).set({
      ownerUid: AGENT_A_UID,
      businessName: "Alpha Luxury",
      ownerName: "Agent Alpha",
      phone: "08031234567",
      categoryFocus: "Perfumes",
      status: "APPROVED",
      commissionPercent: 10,
      totalSalesNgn: 0,
      pendingPayoutNgn: 0,
      paidOutNgn: 0,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).set({
      ownerUid: AGENT_A_UID,
      businessName: "Alpha Luxury",
      ownerName: "Agent Alpha",
      phone: "08031234567",
      categoryFocus: "Perfumes",
      status: "PENDING",
      commissionPercent: 10,
      totalSalesNgn: 0,
      pendingPayoutNgn: 0,
      paidOutNgn: 0,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    admin.collection("shop_sellers").doc(AGENT_A_UID).update({
      status: "APPROVED",
      commissionPercent: 8,
      updatedAt: pastDate(4000),
    })
  );

  // Admin creates China Import shipment
  await assertSucceeds(
    admin.collection("shop_imports").doc("imp_1").set({
      reference: "CN-000001",
      supplierName: "Guangzhou Gold Co",
      productName: "18K Earring Assortment",
      quantity: 200,
      shippingMode: "AIR",
      rmbCostTotal: 4000,
      ngnPerRmb: 220,
      productCostNgn: 880000,
      freightCostNgn: 180000,
      customsCostNgn: 90000,
      localTransportNgn: 30000,
      otherCostNgn: 0,
      totalLandedCostNgn: 1180000,
      unitLandedCostNgn: 5900,
      targetSellingUnitNgn: 12000,
      expectedTotalProfitNgn: 1220000,
      status: "ORDERED",
      actorUid: ADMIN_UID,
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Multi-photo/video products, transferTrackingId orders, and buyer-seller direct chat RBAC", async () => {
  await seedBaseFixtures();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(8000);

  // Admin can save product with up to 5 photos + videoUrl
  const baseProduct = {
    sku: "SET-001",
    name: "Royal Gold Necklace Set",
    description: "5 photos + video showcase",
    category: "NECKLACES",
    variantLabel: "18K Gold",
    costPriceNgn: 20000,
    wholesalePriceNgn: 28000,
    retailPriceNgn: 35000,
    discountPriceNgn: 0,
    stockQty: 5,
    lowStockThreshold: 2,
    branchId: "MAIN",
    sellerUid: "BAQEER",
    sellerName: "Baqeer SmartX",
    imageUrls: ["https://img/1.jpg", "https://img/2.jpg", "https://img/3.jpg", "https://img/4.jpg", "https://img/5.jpg"],
    videoUrl: "https://video/showcase.mp4",
    featured: true,
    active: true,
    createdAt: t,
    updatedAt: t,
  };
  await assertSucceeds(admin.collection("shop_products").doc("prd_media_ok").set(baseProduct));

  // More than 5 photos must be rejected
  await assertFails(
    admin.collection("shop_products").doc("prd_media_too_many").set({
      ...baseProduct,
      sku: "SET-002",
      imageUrls: ["1", "2", "3", "4", "5", "6"],
    })
  );

  // Buyer can place BANK_TRANSFER order with transferTrackingId
  await assertSucceeds(
    agentA.collection("shop_orders").doc("ord_trk_1").set({
      orderNumber: "BSX-270101-TRK01",
      channel: "STOREFRONT",
      buyerUid: AGENT_A_UID,
      buyerName: "Agent Alpha",
      buyerPhone: "08031234567",
      deliveryAddress: "Kano",
      itemsSummary: "1x Royal Gold Necklace Set",
      itemCount: 1,
      subtotalNgn: 35000,
      discountNgn: 0,
      deliveryFeeNgn: 1500,
      totalNgn: 36500,
      totalCostNgn: 20000,
      couponCode: "",
      paymentMethod: "BANK_TRANSFER",
      transferTrackingId: "BSX-TRK-9K4M2P",
      branchId: "MAIN",
      status: "PENDING",
      timelineNote: "Awaiting bank transfer confirmation",
      sellerCommissionNgn: 0,
      handledByUid: AGENT_A_UID,
      handledByName: "Agent Alpha",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Non-admin buyer can check if a brand-new chat thread exists before creating it (no PERMISSION_DENIED)
  const newThreadSnap = await assertSucceeds(
    agentA.collection("shop_chats").doc("chat_a_new_check").get()
  );
  if (newThreadSnap.exists) throw new Error("Expected non-existent chat snapshot");

  // Direct Buyer-Seller Chat Thread RBAC
  await assertSucceeds(
    agentA.collection("shop_chats").doc("chat_a_1").set({
      buyerUid: AGENT_A_UID,
      buyerName: "Agent Alpha",
      sellerUid: "BAQEER",
      sellerName: "Baqeer SmartX",
      productId: "prd_media_ok",
      productName: "Royal Gold Necklace Set",
      lastMessage: "",
      lastSenderUid: AGENT_A_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Cross-user (Agent B) cannot read or message Agent A's existing thread
  await assertFails(agentB.collection("shop_chats").doc("chat_a_1").get());
  await assertFails(
    agentB.collection("shop_chats").doc("chat_a_1").collection("messages").doc("m_bad").set({
      senderUid: AGENT_B_UID,
      senderName: "Agent Beta",
      text: "Snooping",
      createdAt: t,
    })
  );

  // Buyer sends message & Admin replies
  await assertSucceeds(
    agentA.collection("shop_chats").doc("chat_a_1").collection("messages").doc("m_1").set({
      senderUid: AGENT_A_UID,
      senderName: "Agent Alpha",
      text: "Is the necklace still available?",
      createdAt: t,
    })
  );
  await assertSucceeds(admin.collection("shop_chats").doc("chat_a_1").get());
  await assertSucceeds(
    admin.collection("shop_chats").doc("chat_a_1").collection("messages").doc("m_2").set({
      senderUid: ADMIN_UID,
      senderName: "Ops Admin",
      text: "Yes! Ready for dispatch today.",
      createdAt: pastDate(4000),
    })
  );

  // Messages are immutable (no update / delete)
  await assertFails(
    agentA.collection("shop_chats").doc("chat_a_1").collection("messages").doc("m_1").update({
      text: "Tampered",
    })
  );
  await assertFails(
    admin.collection("shop_chats").doc("chat_a_1").collection("messages").doc("m_1").delete()
  );
});

test("Multi-vendor marketplace: seller profiles & bank info, own-product CRUD, sole vs multi-seller orders, notifications, seller chat", async () => {
  await seedBaseFixtures();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(10000);

  // Agent A applies as a seller with bank transfer details (starts PENDING)
  await assertSucceeds(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).set({
      ownerUid: AGENT_A_UID,
      businessName: "Kano Gold Plaza",
      ownerName: "Agent Alpha",
      phone: "08031112222",
      categoryFocus: "Jewelry & Fabrics",
      bankName: "Opay",
      accountName: "Kano Gold Plaza",
      accountNumber: "8031112222",
      status: "PENDING",
      commissionPercent: 5,
      totalSalesNgn: 0,
      pendingPayoutNgn: 0,
      paidOutNgn: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Another user (Agent B) cannot read Agent A's PENDING seller application
  await assertFails(agentB.collection("shop_sellers").doc(AGENT_A_UID).get());

  // Seller owner can update own bank/shop details, but CANNOT self-approve or alter commission/sales
  await assertSucceeds(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).update({
      bankName: "Moniepoint",
      accountName: "Kano Gold Ltd",
      accountNumber: "5012345678",
      phone: "08039998888",
      updatedAt: pastDate(8000),
    })
  );
  await assertFails(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).update({
      status: "APPROVED",
      updatedAt: pastDate(7500),
    })
  );
  await assertFails(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).update({
      commissionPercent: 0,
      updatedAt: pastDate(7500),
    })
  );
  await assertFails(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).update({
      totalSalesNgn: 500000,
      updatedAt: pastDate(7500),
    })
  );

  // Admin approves seller and sends SELLER_STATUS_UPDATE notification
  await assertSucceeds(
    admin.collection("shop_sellers").doc(AGENT_A_UID).update({
      status: "APPROVED",
      commissionPercent: 7,
      updatedAt: pastDate(7000),
    })
  );
  await assertSucceeds(
    admin.collection("notifications").doc("ntf_seller_ok").set({
      recipientUid: AGENT_A_UID,
      title: "Your Shop is Approved!",
      message: "You can now list products in SmartX Market.",
      type: "SELLER_STATUS_UPDATE",
      read: false,
      referenceId: AGENT_A_UID,
      createdAt: pastDate(7000),
    })
  );

  // Signed-in buyer (Agent B) can now read & query APPROVED sellers (to view shops & bank info)
  await assertSucceeds(agentB.collection("shop_sellers").doc(AGENT_A_UID).get());
  await assertSucceeds(
    agentB.collection("shop_sellers").where("status", "==", "APPROVED").get()
  );

  // Admin creates a Baqeer SmartX product
  const baseProd = {
    sku: "BSX-001",
    name: "Baqeer Official Watch",
    description: "Official store product",
    category: "WATCHES",
    variantLabel: "Silver",
    costPriceNgn: 10000,
    wholesalePriceNgn: 14000,
    retailPriceNgn: 18000,
    discountPriceNgn: 0,
    stockQty: 10,
    lowStockThreshold: 2,
    branchId: "MAIN",
    sellerUid: "BAQEER",
    sellerName: "Baqeer SmartX",
    featured: true,
    active: true,
    createdAt: t,
    updatedAt: t,
  };
  await assertSucceeds(admin.collection("shop_products").doc("prd_admin").set(baseProd));

  // Approved seller (Agent A) can create, update, and delete OWN product
  await assertSucceeds(
    agentA.collection("shop_products").doc("prd_seller_a").set({
      ...baseProd,
      sku: "KGP-001",
      name: "Kano Gold Bangle",
      sellerUid: AGENT_A_UID,
      sellerName: "Kano Gold Plaza",
      featured: false,
    })
  );
  await assertSucceeds(
    agentA.collection("shop_products").doc("prd_seller_a").update({
      retailPriceNgn: 19500,
      updatedAt: pastDate(6000),
    })
  );

  // Approved seller CANNOT create product spoofed as another seller, or edit/delete Admin's product
  await assertFails(
    agentA.collection("shop_products").doc("prd_spoof").set({
      ...baseProd,
      sku: "SPF-001",
      sellerUid: "BAQEER",
    })
  );
  await assertFails(
    agentA.collection("shop_products").doc("prd_admin").update({
      retailPriceNgn: 100,
      updatedAt: pastDate(6000),
    })
  );
  await assertFails(agentA.collection("shop_products").doc("prd_admin").delete());
  await assertFails(agentB.collection("shop_products").doc("prd_seller_a").delete());

  // Buyer (Agent B) places single-seller order for Agent A & notifies Agent A
  const orderBase = {
    orderNumber: "BSX-270101-SLR01",
    channel: "STOREFRONT",
    buyerUid: AGENT_B_UID,
    buyerName: "Agent Beta",
    buyerPhone: "08023334444",
    deliveryAddress: "Abuja",
    itemsSummary: "1x Kano Gold Bangle",
    itemCount: 1,
    subtotalNgn: 19500,
    discountNgn: 0,
    deliveryFeeNgn: 1500,
    totalNgn: 21000,
    totalCostNgn: 10000,
    couponCode: "",
    paymentMethod: "BANK_TRANSFER",
    transferTrackingId: "BSX-TRK-SLR01",
    branchId: "MAIN",
    status: "PENDING",
    timelineNote: "Awaiting transfer",
    sellerCommissionNgn: 0,
    handledByUid: AGENT_B_UID,
    handledByName: "Agent Beta",
    createdAt: t,
    updatedAt: t,
  };
  await assertSucceeds(
    agentB.collection("shop_orders").doc("ord_solo").set({
      ...orderBase,
      sellerUids: [AGENT_A_UID],
    })
  );
  await assertSucceeds(
    agentB.collection("notifications").doc("ntf_to_seller").set({
      recipientUid: AGENT_A_UID,
      title: "New Sale! BSX-270101-SLR01",
      message: "Agent Beta ordered your item",
      type: "SHOP_ORDER_SUBMITTED",
      read: false,
      referenceId: "ord_solo",
      createdAt: t,
    })
  );
  // Buyer cannot send fake SHOP_ORDER_SUBMITTED to a non-seller user
  await assertFails(
    agentA.collection("notifications").doc("ntf_to_random").set({
      recipientUid: AGENT_B_UID,
      title: "Fake Sale",
      message: "Spam",
      type: "SHOP_ORDER_SUBMITTED",
      read: false,
      referenceId: "ord_solo",
      createdAt: t,
    })
  );

  // Seller (Agent A) can query & update status on single-seller order
  await assertSucceeds(
    agentA.collection("shop_orders").where("sellerUids", "array-contains", AGENT_A_UID).get()
  );
  await assertSucceeds(
    agentA.collection("shop_orders").doc("ord_solo").update({
      status: "DISPATCHED",
      timelineNote: "Sent via GIG Logistics",
      handledByUid: AGENT_A_UID,
      handledByName: "Agent Alpha",
      updatedAt: pastDate(4000),
    })
  );

  // Multi-seller order: Agent A can read it, CANNOT update its status directly
  await assertSucceeds(
    agentB.collection("shop_orders").doc("ord_multi").set({
      ...orderBase,
      orderNumber: "BSX-270101-MLT01",
      sellerUids: [AGENT_A_UID, "BAQEER"],
    })
  );
  await assertSucceeds(agentA.collection("shop_orders").doc("ord_multi").get());
  await assertFails(
    agentA.collection("shop_orders").doc("ord_multi").update({
      status: "DISPATCHED",
      timelineNote: "Unauthorized change",
      handledByUid: AGENT_A_UID,
      handledByName: "Agent Alpha",
      updatedAt: pastDate(3000),
    })
  );

  // Buyer-to-Seller direct chat: Agent B messages Agent A, Agent A lists & replies
  await assertSucceeds(
    agentB.collection("shop_chats").doc("chat_b_to_a").set({
      buyerUid: AGENT_B_UID,
      buyerName: "Agent Beta",
      sellerUid: AGENT_A_UID,
      sellerName: "Kano Gold Plaza",
      productId: "prd_seller_a",
      productName: "Kano Gold Bangle",
      lastMessage: "",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    agentA.collection("shop_chats").where("sellerUid", "==", AGENT_A_UID).get()
  );
  await assertSucceeds(
    agentA.collection("shop_chats").doc("chat_b_to_a").collection("messages").doc("msg_reply").set({
      senderUid: AGENT_A_UID,
      senderName: "Agent Alpha",
      text: "Yes, in stock and ready to ship!",
      createdAt: pastDate(2000),
    })
  );

  // Approved seller can delete their own product
  await assertSucceeds(agentA.collection("shop_products").doc("prd_seller_a").delete());
});

test("User & Company KYC verification and public blue verified_badges RBAC", async () => {
  await seedBaseFixtures();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(10000);

  // Agent A submits Company KYC (starts PENDING)
  await assertSucceeds(
    agentA.collection("shop_kyc").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      userName: "Agent Alpha",
      userEmail: "agenta@baqeer.com",
      kycType: "COMPANY",
      fullName: "Alpha Director",
      idType: "NIN",
      idNumber: "12345678901",
      companyName: "Kano Gold Ltd",
      rcNumber: "RC123456",
      tinNumber: "TIN998877",
      businessAddress: "Kano Municipal",
      documentImageUrl: "data:image/jpeg;base64,/9j/4AAQ",
      cacDocImageUrl: "data:image/jpeg;base64,/9j/4AAQ",
      status: "PENDING",
      adminNote: "",
      reviewedByUid: "",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Agent A notifies ADMIN_TEAM of KYC_STATUS_UPDATE
  await assertSucceeds(
    agentA.collection("notifications").doc("ntf_kyc_1").set({
      recipientUid: "ADMIN_TEAM",
      title: "New KYC Submission",
      message: "Kano Gold Ltd submitted Company KYC.",
      type: "KYC_STATUS_UPDATE",
      read: false,
      referenceId: AGENT_A_UID,
      createdAt: t,
    })
  );

  // Privacy: Agent B CANNOT read Agent A's private KYC or list shop_kyc
  await assertFails(agentB.collection("shop_kyc").doc(AGENT_A_UID).get());
  await assertFails(agentB.collection("shop_kyc").get());

  // Security: Agent A CANNOT self-approve KYC or forge verified_badges
  await assertFails(
    agentA.collection("shop_kyc").doc(AGENT_A_UID).update({
      status: "APPROVED",
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    agentA.collection("verified_badges").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      badgeType: "COMPANY",
      label: "Kano Gold Ltd",
      verified: true,
      updatedAt: pastDate(5000),
    })
  );

  // Agent B submits Individual USER KYC
  await assertSucceeds(
    agentB.collection("shop_kyc").doc(AGENT_B_UID).set({
      userId: AGENT_B_UID,
      userName: "Agent Beta",
      userEmail: "agentb@baqeer.com",
      kycType: "USER",
      fullName: "Beta Citizen",
      idType: "PASSPORT",
      idNumber: "A12345678",
      companyName: "",
      rcNumber: "",
      tinNumber: "",
      businessAddress: "",
      documentImageUrl: "",
      cacDocImageUrl: "",
      status: "PENDING",
      adminNote: "",
      reviewedByUid: "",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Admin lists all KYC, rejects Agent B, approves Agent A (creates public blue badge)
  await assertSucceeds(admin.collection("shop_kyc").get());
  await assertSucceeds(
    admin.collection("shop_kyc").doc(AGENT_B_UID).update({
      status: "REJECTED",
      adminNote: "Upload clearer passport photo",
      reviewedByUid: ADMIN_UID,
      reviewedAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    agentB.collection("shop_kyc").doc(AGENT_B_UID).update({
      status: "PENDING",
      adminNote: "",
      documentImageUrl: "data:image/jpeg;base64,/9j/4AAQ",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    admin.collection("shop_kyc").doc(AGENT_A_UID).update({
      status: "APPROVED",
      adminNote: "Verified CAC & Director ID",
      reviewedByUid: ADMIN_UID,
      reviewedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    admin.collection("verified_badges").doc(AGENT_A_UID).set({
      userId: AGENT_A_UID,
      badgeType: "COMPANY",
      label: "Kano Gold Ltd",
      verified: true,
      updatedAt: pastDate(2000),
    })
  );

  // Any signed-in user can read public verified_badges (zero PII) to render blue checkmark
  await assertSucceeds(agentB.collection("verified_badges").doc(AGENT_A_UID).get());
  await assertSucceeds(agentB.collection("verified_badges").get());
  await assertFails(admin.collection("shop_kyc").doc(AGENT_A_UID).delete());
});

test("Product reviews (shop_reviews): signed-in read, valid rating/comment create, author/admin update & delete", async () => {
  await seedBaseFixtures();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const agentB = testEnv.authenticatedContext(AGENT_B_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(8000);

  // Unauthenticated denied
  await assertFails(unauth.collection("shop_reviews").get());

  // Valid review creation by Agent A
  const validReview = {
    productId: "prd_1",
    sellerUid: "BAQEER",
    buyerUid: AGENT_A_UID,
    buyerName: "Agent Alpha",
    rating: 5,
    comment: "Excellent quality, fast delivery!",
    variantLabel: "50ml Bottle",
    createdAt: t,
  };
  await assertSucceeds(agentA.collection("shop_reviews").doc("rev_1").set(validReview));

  // Invalid ratings, spoofed buyerUid, or too-short comment rejected
  await assertFails(
    agentA.collection("shop_reviews").doc("rev_r0").set({ ...validReview, rating: 0 })
  );
  await assertFails(
    agentA.collection("shop_reviews").doc("rev_r6").set({ ...validReview, rating: 6 })
  );
  await assertFails(
    agentA.collection("shop_reviews").doc("rev_spoof").set({ ...validReview, buyerUid: AGENT_B_UID })
  );
  await assertFails(
    agentA.collection("shop_reviews").doc("rev_short").set({ ...validReview, comment: "a" })
  );

  // Signed-in users can read & list reviews
  await assertSucceeds(agentB.collection("shop_reviews").doc("rev_1").get());
  await assertSucceeds(agentB.collection("shop_reviews").get());

  // Cross-user update & delete denied
  await assertFails(
    agentB.collection("shop_reviews").doc("rev_1").update({
      rating: 1,
      comment: "Fake edit",
    })
  );
  await assertFails(agentB.collection("shop_reviews").doc("rev_1").delete());

  // Author can update own review
  await assertSucceeds(
    agentA.collection("shop_reviews").doc("rev_1").update({
      rating: 4,
      comment: "Updated: very good overall!",
    })
  );

  // Admin can delete a review (moderation)
  await assertSucceeds(admin.collection("shop_reviews").doc("rev_1").delete());
});

test("Shop & Company logoUrl uploads on shop_sellers and shop_settings", async () => {
  await seedBaseFixtures();
  const agentA = testEnv.authenticatedContext(AGENT_A_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const t = pastDate(8000);
  const sampleLogo = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQ==";

  // Seller can create application with logoUrl
  await assertSucceeds(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).set({
      ownerUid: AGENT_A_UID,
      businessName: "Kano Gold Plaza",
      ownerName: "Agent Alpha",
      phone: "08031112222",
      categoryFocus: "Jewelry",
      logoUrl: sampleLogo,
      status: "PENDING",
      commissionPercent: 10,
      totalSalesNgn: 0,
      pendingPayoutNgn: 0,
      paidOutNgn: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Seller can update own logoUrl
  await assertSucceeds(
    agentA.collection("shop_sellers").doc(AGENT_A_UID).update({
      logoUrl: "data:image/jpeg;base64,/9j/NEWLOGO==",
      updatedAt: pastDate(4000),
    })
  );

  // Non-admin cannot set official company logo in shop_settings
  await assertFails(
    agentA.collection("shop_settings").doc("store").set({
      businessName: "BAQEER SMARTX LIMITED",
      defaultLanguage: "EN",
      logoUrl: sampleLogo,
      updatedAt: t,
    })
  );

  // Admin can save official company logo in shop_settings
  await assertSucceeds(
    admin.collection("shop_settings").doc("store").set({
      businessName: "BAQEER SMARTX LIMITED",
      defaultLanguage: "EN",
      logoUrl: sampleLogo,
      updatedAt: t,
    })
  );
});


