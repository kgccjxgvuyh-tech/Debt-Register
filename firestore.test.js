const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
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

test("Staff accounts: allows only the 4 fixed IDs and rejects 5th or deletion", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("staff_accounts").doc("general_manager").set({
      username: "غسان",
      displayName: "غسان",
      roleLabel: "المدير العام",
      roleType: "GENERAL_MANAGER",
      passcodeSalt: "0123456789abcdef0123456789abcdef",
      passcodeHash: "a".repeat(64),
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allow manager passcode update while keeping name fixed
  await assertSucceeds(
    db.collection("staff_accounts").doc("general_manager").update({
      passcodeSalt: "fedcba9876543210fedcba9876543210",
      passcodeHash: "c".repeat(64),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject renaming general_manager
  await assertFails(
    db.collection("staff_accounts").doc("general_manager").update({
      username: "اسم اخر",
      displayName: "اسم اخر",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Allow creating admin_first and renaming username/passcode
  await assertSucceeds(
    db.collection("staff_accounts").doc("admin_first").set({
      username: "إداري أول",
      displayName: "إداري أول",
      roleLabel: "إداري أول",
      roleType: "ADMIN_FIRST",
      passcodeSalt: "0123456789abcdef0123456789abcdef",
      passcodeHash: "d".repeat(64),
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    db.collection("staff_accounts").doc("admin_first").update({
      username: "مصطفى",
      displayName: "مصطفى",
      passcodeSalt: "fedcba9876543210fedcba9876543210",
      passcodeHash: "e".repeat(64),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject 5th unauthorized staff account
  await assertFails(
    db.collection("staff_accounts").doc("yard_staff").set({
      username: "ساحة",
      displayName: "ساحة",
      roleLabel: "ساحة",
      roleType: "ADMIN_FIRST",
      passcodeSalt: "0123456789abcdef0123456789abcdef",
      passcodeHash: "b".repeat(64),
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject deletion
  await assertFails(db.collection("staff_accounts").doc("general_manager").delete());
});

test("People & Transactions: atomic create, overpayment rejection, immutability, and printCount increment", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const batch = db.batch();
  const personRef = db.collection("people").doc("person_1");
  const txRef = db.collection("transactions").doc("tx_1");

  batch.set(personRef, {
    name: "أحمد محمد",
    normalizedName: "احمد محمد",
    totalDebt: 3000000,
    totalPaid: 0,
    remaining: 3000000,
    lastActivityAt: now,
    createdAt: now,
    createdByAccountId: "general_manager",
    createdByName: "غسان",
    createdByRole: "المدير العام",
    updatedAt: now,
  });

  batch.set(txRef, {
    receiptNumber: 1,
    personId: "person_1",
    personName: "أحمد محمد",
    type: "DEBT",
    amount: 3000000,
    balanceAfter: 3000000,
    totalDebtAfter: 3000000,
    totalPaidAfter: 0,
    recordedByAccountId: "general_manager",
    recordedByName: "غسان",
    recordedByRole: "المدير العام",
    printCount: 0,
    createdAt: now,
  });

  await assertSucceeds(batch.commit());

  // Reject deleting an individual transaction while its person still exists
  await assertFails(txRef.delete());

  // Reject modifying transaction amount
  await assertFails(txRef.update({ amount: 1000000 }));

  // Allow incrementing printCount from 0 -> 1
  await assertSucceeds(
    txRef.update({
      printCount: 1,
      lastPrintedAt: new Date(Date.now() - 500),
    })
  );

  // Reject overpayment (totalPaid > totalDebt)
  await assertFails(
    personRef.update({
      totalPaid: 4000000,
      remaining: -1000000,
      lastActivityAt: now,
      updatedAt: now,
    })
  );

  // Allow atomic batch deleting the person and their transactions
  const deleteBatch = db.batch();
  deleteBatch.delete(txRef);
  deleteBatch.delete(personRef);
  await assertSucceeds(deleteBatch.commit());
});

test("Notifications: allow create with empty readByAccountIds, allow per-user read mark, reject delete or content edit", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const notifRef = db.collection("notifications").doc("nt_test_1");

  await assertSucceeds(
    notifRef.set({
      type: "DEBT",
      message: "تمت إضافة دين جديد على أحمد بمبلغ 500,000 دينار، والباقي عليه 500,000 دينار، سجّله غسان (المدير العام).",
      personId: "person_1",
      personName: "أحمد",
      amount: 500000,
      remainingAfter: 500000,
      recordedByAccountId: "general_manager",
      recordedByName: "غسان",
      recordedByRole: "المدير العام",
      readByAccountIds: [],
      sortSeq: 1,
      createdAt: now,
    })
  );

  // Per-user mark as read succeeds
  await assertSucceeds(notifRef.update({ readByAccountIds: ["general_manager"] }));
  await assertSucceeds(notifRef.update({ readByAccountIds: ["general_manager", "admin_first"] }));

  // Removing another user's read receipt fails
  await assertFails(notifRef.update({ readByAccountIds: ["admin_first"] }));

  // Tampering with message or deleting fails
  await assertFails(notifRef.update({ message: "تم التعديل" }));
  await assertFails(notifRef.delete());
});
