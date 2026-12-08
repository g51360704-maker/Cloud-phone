const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cloudrig_01";
const BOB_UID = "bob_cloudrig_02";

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

function validPhonePayload(uid, now) {
  return {
    userId: uid,
    name: "Node-01 · RO Origin",
    gameTitle: "Ragnarok Origin",
    gameGenre: "MMO",
    tier: "TITAN_PRO",
    region: "SG-1",
    status: "RUNNING",
    farmMode: "AUTO_QUEST",
    resolution: "1080p",
    fpsLimit: 60,
    ecoMode: true,
    autoRestart: true,
    antiAfkIntervalSec: 45,
    pingMs: 18,
    cpuLoadPct: 42,
    ramUsedMb: 4800,
    totalUptimeMinutes: 1440,
    cyclesCompleted: 120,
    activeMacroName: "Auto Daily & Potions",
    createdAt: now,
    updatedAt: now,
  };
}

function validMacroPayload(uid, now) {
  return {
    userId: uid,
    name: "Auto Daily & Potions",
    targetGame: "Ragnarok Origin",
    scheduleMode: "LOOP_24H",
    intervalSeconds: 30,
    enabled: true,
    steps: ["TAP(540,1420) · Auto Skill", "WAIT(5s)", "TAP(880,320) · Check HP"],
    runCount: 0,
    assignedPhoneId: "phone_01",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any CloudRig collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cloud_phones").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_1").set(validPhonePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("macros").doc("macro_1").set(validMacroPayload(ALICE_UID, now))
  );
});

test("Owner can create, update status, edit config, list, and delete CloudPhone", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const phoneRef = aliceDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_01");

  await assertSucceeds(phoneRef.set(validPhonePayload(ALICE_UID, created)));

  // Action 1: Status & telemetry update
  await assertSucceeds(
    phoneRef.update({
      status: "PAUSED",
      cpuLoadPct: 12,
      ramUsedMb: 2100,
      pingMs: 16,
      totalUptimeMinutes: 1455,
      cyclesCompleted: 125,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Config update
  await assertSucceeds(
    phoneRef.update({
      ecoMode: false,
      fpsLimit: 30,
      farmMode: "DUNGEON_LOOP",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List subcollection
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cloud_phones").get());

  // Delete
  await assertSucceeds(phoneRef.delete());
});

test("Owner can create and update FarmMacro and create immutable FarmLog", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const macroRef = aliceDb.collection("users").doc(ALICE_UID).collection("macros").doc("macro_01");
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("farm_logs").doc("log_01");

  await assertSucceeds(macroRef.set(validMacroPayload(ALICE_UID, created)));
  await assertSucceeds(macroRef.update({ enabled: false, updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(macroRef.update({ runCount: 1, updatedAt: new Date(Date.now() - 500) }));

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      phoneId: "phone_01",
      phoneName: "Node-01 · RO Origin",
      category: "START",
      message: "Started 24/7 AFK farm session",
      createdAt: created,
    })
  );

  // Logs are immutable
  await assertFails(logRef.update({ message: "Tampered log" }));
});

test("Cross-user isolation and security boundary checks fail as expected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_01").set(validPhonePayload(ALICE_UID, now))
  );

  // Bob cannot read, list, update, or delete Alice's cloud phones
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_01").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_phones").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_01").update({
      status: "STOPPED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_01").delete());

  // Reject ghost field / @DocumentId 'id' leakage
  const withGhost = validPhonePayload(ALICE_UID, now);
  withGhost.id = "phone_02";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_02").set(withGhost)
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_03").set(
      validPhonePayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloud_phones").doc("phone_01").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
