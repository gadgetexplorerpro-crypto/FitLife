const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_fitlife_123";
const BOB_UID = "bob_fitlife_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Alex Mercer",
    email: "alex@fitlife.app",
    authProvider: "google",
    mainGoal: "Lose weight",
    dietaryPreference: "Balanced",
    dailyCalorieTarget: 2150,
    proteinTargetG: 150,
    carbsTargetG: 220,
    fatTargetG: 65,
    waterGoalMl: 2500,
    currentWeightKg: 74.0,
    targetWeightKg: 68.0,
    termsAccepted: true,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validDailyLogPayload(epochDay = 20429, timestamp = new Date(Date.now() - 2000)) {
  return {
    epochDay,
    caloriesConsumed: 1850,
    proteinG: 132.5,
    carbsG: 190.0,
    fatG: 58.0,
    waterMl: 2250,
    steps: 8420,
    weightKg: 73.6,
    createdAt: timestamp,
    updatedAt: timestamp,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write /users or daily_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("daily_logs").get()
  );
});

test("Authenticated owner can create, read, partially update, and delete own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyCalorieTarget: 2050,
      currentWeightKg: 73.2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject changing immutable userId or createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId 'id' injection
  await assertFails(
    aliceDb.collection("users").doc("alice_other").set({
      ...validProfilePayload("alice_other", created),
      id: "alice_other",
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyCalorieTarget: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's profile or logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("day_20429").set(validDailyLogPayload(20429, created))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("day_20429").delete()
  );
});

test("Authenticated owner can list, create, update, and delete daily_logs subcollection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs");
  const created = new Date(Date.now() - 10000);

  // Empty collection list succeeds cleanly
  await assertSucceeds(logsRef.get());

  await assertSucceeds(logsRef.doc("day_20429").set(validDailyLogPayload(20429, created)));
  await assertSucceeds(logsRef.get());
  await assertSucceeds(
    logsRef.doc("day_20429").update({
      waterMl: 2600,
      steps: 10200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    logsRef.doc("day_20429").update({
      epochDay: 20430,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(logsRef.doc("day_20429").delete());
});
