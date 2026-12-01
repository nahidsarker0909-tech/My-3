const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("units").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("units").doc("u1").set({
      unitNumber: "2A",
      monthlyRent: 15000,
      status: "VACANT",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's property data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      houseName: "Nahid Ar Bari",
      accountRole: "OWNER",
      defaultElectricRate: 8.5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tenants").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("units").doc("u1").set({
      unitNumber: "1A",
      monthlyRent: 12000,
      status: "VACANT",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner CRUD & validation: valid unit, tenant, bill, payment, expense, smsLog succeed; ghost fields & immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // 1. Unit create + partial update + reject ghost field
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("units").doc("unit_2a").set({
      unitNumber: "2A",
      floor: "2nd",
      monthlyRent: 18000,
      status: "OCCUPIED",
      defaultWaterBill: 500,
      defaultGasBill: 1080,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("units").doc("unit_2a").update({
      monthlyRent: 19000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("units").doc("unit_2a").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("units").doc("unit_bad").set({
      id: "unit_bad",
      unitNumber: "3A",
      monthlyRent: 15000,
      status: "VACANT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Tenant create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tenants").doc("t1").set({
      name: "Karim Uddin",
      phone: "01711223344",
      unitId: "unit_2a",
      unitNumber: "2A",
      monthlyRent: 19000,
      advanceAmount: 38000,
      moveInDate: "2026-01-01",
      agreementExpiryDate: "2026-12-31",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tenants").get());

  // 3. Bill create (Electricity with meter reading) & partial payment update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").set({
      tenantId: "t1",
      tenantName: "Karim Uddin",
      tenantPhone: "01711223344",
      unitId: "unit_2a",
      unitNumber: "2A",
      billingMonth: "2026-12",
      billCategory: "ELECTRICITY",
      amount: 1275,
      previousDue: 200,
      paidAmount: 0,
      dueDate: "2026-12-10",
      status: "DUE",
      prevMeterReading: 1200,
      currMeterReading: 1350,
      unitRate: 8.5,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").update({
      paidAmount: 1475,
      status: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 4. Payment create & future timestamp rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      receiptNumber: "NAB-202612-001",
      tenantId: "t1",
      tenantName: "Karim Uddin",
      tenantPhone: "01711223344",
      unitId: "unit_2a",
      unitNumber: "2A",
      billId: "bill_1",
      billingMonth: "2026-12",
      category: "ELECTRICITY",
      paymentMethod: "BKASH",
      amount: 1475,
      paymentStatus: "PAID",
      transactionId: "TRX987654",
      paidDateTime: "2026-12-01 11:45",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_bad").set({
      receiptNumber: "NAB-202612-002",
      tenantId: "t1",
      tenantName: "Karim Uddin",
      unitId: "unit_2a",
      unitNumber: "2A",
      billingMonth: "2026-12",
      category: "RENT",
      paymentMethod: "CASH",
      amount: 1000,
      paymentStatus: "PAID",
      paidDateTime: "2026-12-01 11:45",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // 5. Expense & SMS log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      title: "Water Pump Servicing",
      category: "MAINTENANCE",
      billingMonth: "2026-12",
      amount: 1500,
      expenseDate: "2026-12-01",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("smsLogs").doc("sms_1").set({
      tenantId: "t1",
      tenantName: "Karim Uddin",
      phone: "01711223344",
      smsType: "RENT_CONFIRMATION",
      message: "Dear Karim Uddin, your payment of 1475 BDT is received.",
      sentDateTime: "2026-12-01 11:46",
      createdAt: created,
      updatedAt: created,
    })
  );
});
