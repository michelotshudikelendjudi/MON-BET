const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Alice MonBet",
    email: "alice@example.com",
    countryIso: "CD",
    phoneNumber: "812345678",
    usedPromoCode: "",
    personalReferralCode: "MB-CD5678",
    invitedCount: 0,
    selectedCurrency: "CDF",
    balanceCdf: 50000,
    balanceUsd: 20,
    bonusBalanceCdf: 0,
    bonusBalanceUsd: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validTicketPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    ticketCode: "123456",
    createdAtLabel: "30/12 19:00",
    status: "PENDING",
    currency: "CDF",
    stakeAmount: 5000,
    combinedOdds: 2.5,
    potentialGain: 12500,
    picksSummary: ["Real Madrid - Barcelona • 1 (2.50)"],
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validTransactionPayload(uid, overrides = {}) {
  return {
    userId: uid,
    type: "DEPOSIT",
    label: "Dépôt simulé via M-Pesa (••••5678) • Réf DEP-123456",
    amount: 5000,
    currency: "CDF",
    timestampLabel: "19:00",
    createdAt: new Date(Date.now() - 3000),
    ...overrides,
  };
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("tickets").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("User profile: owner CRUD, no listing, no extra fields, no future timestamps, no cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing /users is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    balanceCdf: 999999,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Valid partial update preserving createdAt
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    balanceCdf: 45000,
    usedPromoCode: "MONBET26",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject ghost field (shadow update)
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject negative balance
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    balanceCdf: -100,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject future timestamp
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    balanceCdf: 46000,
    updatedAt: new Date(Date.now() + 60000),
  }));

  // Reject @DocumentId "id" field on create
  await assertFails(aliceDb.collection("users").doc("extra_id_user").set(
    validProfilePayload("extra_id_user", { id: "extra_id_user" })
  ));
});

test("Bet tickets: create PENDING, owner list, transition to CASHED_OUT, block edits after terminal state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ticketRef = aliceDb.collection("users").doc(ALICE_UID).collection("tickets").doc("123456");

  // Must start as PENDING
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tickets").doc("bad_win").set(
      validTicketPayload(ALICE_UID, { status: "WON" })
    )
  );

  // Valid create + list
  await assertSucceeds(ticketRef.set(validTicketPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tickets").get());

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tickets").doc("123456").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tickets").get());

  // Cannot tamper with stakeAmount on update
  await assertFails(ticketRef.update({
    stakeAmount: 99999,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Valid transition PENDING -> CASHED_OUT
  await assertSucceeds(ticketRef.update({
    status: "CASHED_OUT",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Terminal state locked: CASHED_OUT -> WON must fail
  await assertFails(ticketRef.update({
    status: "WON",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Wallet transactions: append-only create & list, update forbidden, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001");

  await assertSucceeds(txRef.set(validTransactionPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  // Append-only: updates always denied
  await assertFails(txRef.update({ amount: 999999 }));

  // Negative amount rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_neg").set(
      validTransactionPayload(ALICE_UID, { amount: -500 })
    )
  );

  // Invalid operation type rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set(
      validTransactionPayload(ALICE_UID, { type: "HACKED" })
    )
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001").get());
});
