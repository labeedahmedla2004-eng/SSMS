const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const MANAGER_UID = "manager_001";
const TECH_UID = "tech_001";
const TECH2_UID = "tech_002";
const ACCOUNTANT_UID = "acct_001";
const ALICE_UID = "cust_alice";
const BOB_UID = "cust_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = (msAgo = 5000) => new Date(Date.now() - msAgo);

async function seedRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = pastTime(10000);
    const profiles = [
      { userId: ADMIN_UID, displayName: "System Admin", email: "labeedahmedla2004@gmail.com", role: "ADMINISTRATOR" },
      { userId: MANAGER_UID, displayName: "Ops Manager", email: "manager@ssms.local", role: "MANAGER" },
      { userId: TECH_UID, displayName: "Alex Tech", email: "tech1@ssms.local", role: "TECHNICIAN", technicianType: "EMPLOYED" },
      { userId: TECH2_UID, displayName: "Sam Freelance", email: "tech2@ssms.local", role: "TECHNICIAN", technicianType: "FREELANCE" },
      { userId: ACCOUNTANT_UID, displayName: "Pat Accountant", email: "acct@ssms.local", role: "ACCOUNTANT" },
      { userId: ALICE_UID, displayName: "Alice Home", email: "alice@example.com", role: "CUSTOMER" },
      { userId: BOB_UID, displayName: "Bob Bistro", email: "bob@example.com", role: "CUSTOMER" },
    ];
    for (const p of profiles) {
      await db.collection("users").doc(p.userId).set({
        userId: p.userId,
        displayName: p.displayName,
        email: p.email,
        phone: "555-0100",
        role: p.role,
        customerType: "RESIDENTIAL",
        available: true,
        active: true,
        createdAt: now,
        updatedAt: now,
      });
    }
    await db.collection("services").doc("svc_fridge").set({
      category: "APPLIANCE_REPAIR",
      name: "Refrigerator Cooling Repair",
      description: "Compressor, thermostat, and sealed system diagnostics.",
      baseFee: 85.0,
      estimatedDurationMins: 90,
      active: true,
      staffUids: [ADMIN_UID, MANAGER_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("services").doc("svc_inactive").set({
      category: "PLUMBING",
      name: "Legacy Boiler Service",
      description: "Inactive legacy service",
      baseFee: 120.0,
      estimatedDurationMins: 60,
      active: false,
      staffUids: [ADMIN_UID],
      createdAt: now,
      updatedAt: now,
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

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("services").where("active", "==", true).get());
  await assertFails(db.collection("service_requests").get());
  await assertFails(db.collection("jobs").get());
  await assertFails(db.collection("invoices").get());
  await assertFails(db.collection("users").doc("x").get());
});

test("Customer registration prevents role escalation and ghost/future-timestamp payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = pastTime();

  // Valid customer profile create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Home",
      email: "alice@example.com",
      phone: "555-1111",
      role: "CUSTOMER",
      customerType: "RESIDENTIAL",
      available: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid personal + role-specific self-update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Commercial",
      phone: "555-1999",
      customerType: "COMMERCIAL",
      companyName: "Alice Cafe",
      contactPerson: "Alice",
      technicianType: "FREELANCE",
      skills: ["Refrigerator", "Plumbing"],
      available: false,
      updatedAt: pastTime(500),
    })
  );

  // Reject self-escalation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMINISTRATOR",
      updatedAt: pastTime(1000),
    })
  );

  // Reject role escalation on create
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      phone: "555-2222",
      role: "MANAGER",
      customerType: "COMMERCIAL",
      available: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      phone: "555-2222",
      role: "CUSTOMER",
      customerType: "COMMERCIAL",
      available: true,
      active: true,
      isVerified: true,
      createdAt: now,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Customer isolation: addresses, appliances, and service requests", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appliances").doc("app_1").set({
      userId: ALICE_UID,
      category: "REFRIGERATOR",
      brand: "LG",
      model: "LFXS26973S",
      serialNumber: "SN-998811",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's appliance
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appliances").doc("app_1").get());

  // Alice can submit request for active service
  await assertSucceeds(
    aliceDb.collection("service_requests").doc("req_1").set({
      referenceCode: "SR-2026-0001",
      customerId: ALICE_UID,
      customerName: "Alice Home",
      customerType: "RESIDENTIAL",
      serviceCategory: "APPLIANCE_REPAIR",
      serviceId: "svc_fridge",
      serviceName: "Refrigerator Cooling Repair",
      applianceId: "app_1",
      applianceSummary: "LG LFXS26973S",
      urgency: "HIGH",
      description: "Freezer is warm and compressor clicks.",
      serviceAddress: "123 Oak Ave",
      preferredSlot: "2026-12-01 10:00",
      status: "NEW",
      createdByUid: ALICE_UID,
      staffUids: [MANAGER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot book inactive service
  await assertFails(
    aliceDb.collection("service_requests").doc("req_inactive").set({
      referenceCode: "SR-2026-0002",
      customerId: ALICE_UID,
      customerName: "Alice Home",
      customerType: "RESIDENTIAL",
      serviceCategory: "PLUMBING",
      serviceId: "svc_inactive",
      serviceName: "Legacy Boiler Service",
      urgency: "NORMAL",
      description: "Test inactive service",
      serviceAddress: "123 Oak Ave",
      preferredSlot: "2026-12-01 12:00",
      status: "NEW",
      createdByUid: ALICE_UID,
      staffUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds; unfiltered query fails for customer
  await assertSucceeds(aliceDb.collection("service_requests").where("customerId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("service_requests").get());
  await assertFails(bobDb.collection("service_requests").doc("req_1").get());
});

test("Manager workflow, technician isolation, inventory deduction, and accountant invoicing/payments", async () => {
  await seedRoles();
  const now = pastTime();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const tech2Db = testEnv.authenticatedContext(TECH2_UID).firestore();
  const acctDb = testEnv.authenticatedContext(ACCOUNTANT_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("service_requests").doc("req_1").set({
      referenceCode: "SR-2026-0001",
      customerId: ALICE_UID,
      customerName: "Alice Home",
      customerType: "RESIDENTIAL",
      serviceCategory: "APPLIANCE_REPAIR",
      serviceId: "svc_fridge",
      serviceName: "Refrigerator Cooling Repair",
      urgency: "HIGH",
      description: "Not cooling",
      serviceAddress: "123 Oak Ave",
      preferredSlot: "2026-12-01 10:00",
      status: "APPROVED",
      createdByUid: ALICE_UID,
      staffUids: [MANAGER_UID, ACCOUNTANT_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("parts").doc("part_relay").set({
      sku: "APL-RLY-01",
      name: "Compressor Start Relay",
      description: "Universal start relay",
      category: "APPLIANCE_PART",
      quantityOnHand: 5,
      minimumStock: 2,
      unitCost: 12.0,
      unitPrice: 28.0,
      active: true,
      staffUids: [MANAGER_UID, ADMIN_UID],
      createdAt: now,
      updatedAt: now,
    });
  });

  // Manager creates job and assigns TECH_UID
  await assertSucceeds(
    managerDb.collection("jobs").doc("job_1").set({
      referenceCode: "JOB-2026-0001",
      requestId: "req_1",
      customerId: ALICE_UID,
      customerName: "Alice Home",
      customerPhone: "555-1111",
      serviceCategory: "APPLIANCE_REPAIR",
      serviceName: "Refrigerator Cooling Repair",
      serviceAddress: "123 Oak Ave",
      description: "Not cooling",
      scheduledSlot: "2026-12-01 10:00",
      status: "ASSIGNED",
      assignedTechnicianUids: [TECH_UID],
      assignedTechnicianNames: ["Alex Tech"],
      assignmentAcknowledged: false,
      laborCost: 85.0,
      partsTotalCost: 0.0,
      attachmentLabels: [],
      staffUids: [MANAGER_UID, ACCOUNTANT_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Assigned technician can query & update own job; unassigned tech2 cannot
  await assertSucceeds(techDb.collection("jobs").where("assignedTechnicianUids", "array-contains", TECH_UID).get());
  await assertFails(tech2Db.collection("jobs").doc("job_1").get());
  await assertSucceeds(
    techDb.collection("jobs").doc("job_1").update({
      status: "IN_PROGRESS",
      assignmentAcknowledged: true,
      diagnosisNotes: "Faulty start relay",
      updatedAt: pastTime(1000),
    })
  );

  // Technician records part usage and stock deduction
  await assertSucceeds(
    techDb.collection("parts").doc("part_relay").update({
      quantityOnHand: 4,
      updatedAt: pastTime(1000),
    })
  );
  // Cannot set negative stock
  await assertFails(
    techDb.collection("parts").doc("part_relay").update({
      quantityOnHand: -1,
      updatedAt: pastTime(500),
    })
  );

  await assertSucceeds(
    techDb.collection("jobs").doc("job_1").collection("job_parts").doc("jp_1").set({
      partId: "part_relay",
      partName: "Compressor Start Relay",
      quantity: 1,
      unitPrice: 28.0,
      totalPrice: 28.0,
      recordedByUid: TECH_UID,
      customerId: ALICE_UID,
      assignedTechnicianUids: [TECH_UID],
      staffUids: [MANAGER_UID, ACCOUNTANT_UID],
      createdAt: pastTime(900),
    })
  );

  // Accountant issues invoice & records partial payment
  await assertSucceeds(
    acctDb.collection("invoices").doc("inv_1").set({
      referenceCode: "INV-2026-0001",
      jobId: "job_1",
      jobReference: "JOB-2026-0001",
      customerId: ALICE_UID,
      customerName: "Alice Home",
      laborTotal: 85.0,
      partsTotal: 28.0,
      subtotal: 113.0,
      taxRatePercent: 10.0,
      taxAmount: 11.3,
      discountAmount: 0.0,
      totalAmount: 124.3,
      amountPaid: 0.0,
      outstandingBalance: 124.3,
      status: "ISSUED",
      lineItemsSummary: ["Labor: $85.00", "Compressor Start Relay x1: $28.00"],
      issuedByUid: ACCOUNTANT_UID,
      staffUids: [ACCOUNTANT_UID, MANAGER_UID],
      createdAt: pastTime(800),
      updatedAt: pastTime(800),
    })
  );

  // Customer cannot directly create CONFIRMED online payment
  await assertFails(
    aliceDb.collection("payments").doc("pay_spoof").set({
      invoiceId: "inv_1",
      invoiceReference: "INV-2026-0001",
      jobId: "job_1",
      customerId: ALICE_UID,
      amount: 124.3,
      method: "ONLINE",
      status: "CONFIRMED",
      transactionReference: "FAKE-123",
      recordedByUid: ALICE_UID,
      staffUids: [ACCOUNTANT_UID],
      createdAt: pastTime(700),
      updatedAt: pastTime(700),
    })
  );

  // Customer can submit PENDING online payment; Accountant verifies it
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1").set({
      invoiceId: "inv_1",
      invoiceReference: "INV-2026-0001",
      jobId: "job_1",
      customerId: ALICE_UID,
      amount: 60.0,
      method: "ONLINE",
      status: "PENDING",
      transactionReference: "ONL-2026-881",
      recordedByUid: ALICE_UID,
      staffUids: [ACCOUNTANT_UID],
      createdAt: pastTime(600),
      updatedAt: pastTime(600),
    })
  );

  await assertSucceeds(
    acctDb.collection("payments").doc("pay_1").update({
      status: "CONFIRMED",
      verifiedByUid: ACCOUNTANT_UID,
      updatedAt: pastTime(500),
    })
  );

  await assertSucceeds(
    acctDb.collection("invoices").doc("inv_1").update({
      amountPaid: 60.0,
      outstandingBalance: 64.3,
      status: "PARTIALLY_PAID",
      updatedAt: pastTime(500),
    })
  );

  // Bob cannot read Alice's invoice
  await assertFails(testEnv.authenticatedContext(BOB_UID).firestore().collection("invoices").doc("inv_1").get());
});
