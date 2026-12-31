const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
const CAROL = "carol_uid_03";

const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const port = parseInt(portStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function playerDoc(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerUid: uid,
    displayName: "آرش",
    kingdomName: "پارسه",
    level: 2,
    powerScore: 1200,
    allianceId: "",
    allianceTag: "",
    wins: 3,
    daysSurvived: 12,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write players, cloudSaves, or alliances", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("players").limit(30).get());
  await assertFails(db.collection("players").doc(ALICE).set(playerDoc(ALICE)));
  await assertFails(db.collection("alliances").limit(30).get());
  await assertFails(db.collection("players").doc(ALICE).collection("cloudSaves").doc("slot_1").get());
});

test("Player profile create, owner update, leaderboard query, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("players").doc(ALICE).set(playerDoc(ALICE)));
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE).update({
      powerScore: 1450,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("players").doc(ALICE).update({
      powerScore: 9999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Reject cross-user edit
  await assertFails(bobDb.collection("players").doc(ALICE).update({ powerScore: 5 }));
  // Reject extra @DocumentId 'id' field
  await assertFails(
    bobDb.collection("players").doc(BOB).set(playerDoc(BOB, { id: BOB }))
  );
  // Leaderboard bounded query matches Kotlin repository
  await assertSucceeds(
    bobDb.collection("players").orderBy("powerScore", "desc").limit(30).get()
  );
  // Unbounded list must fail
  await assertFails(bobDb.collection("players").get());
});

test("Cloud saves are strictly owner-private", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE).collection("cloudSaves").doc("slot_1").set({
      ownerUid: ALICE,
      slotId: 1,
      title: "جنگ • روز ۵",
      schemaVersion: 2,
      dayNumber: 5,
      population: 32,
      gold: 640,
      buildingsCount: 14,
      clientUpdatedAtMs: Date.now(),
      payloadJson: "{\"day\":5}",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("players").doc(ALICE).collection("cloudSaves").get());
  await assertFails(bobDb.collection("players").doc(ALICE).collection("cloudSaves").doc("slot_1").get());
  await assertFails(bobDb.collection("players").doc(ALICE).collection("cloudSaves").get());
});

test("Alliance batch create, join, chat isolation, resource help, and rank escalation block", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();
  const now = new Date(Date.now() - 2000);
  const alId = "al_iran_01";

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("alliances").doc(alId), {
    name: "شیران پارس",
    tag: "PRS",
    description: "اتحاد بزرگ",
    announcement: "خوش آمدید",
    leaderUid: ALICE,
    leaderName: "آرش",
    level: 1,
    treasuryGold: 0,
    warWins: 0,
    warLosses: 0,
    memberUids: [ALICE],
    memberCount: 1,
    maxMembers: 20,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("alliances").doc(alId).collection("members").doc(ALICE), {
    uid: ALICE,
    allianceId: alId,
    displayName: "آرش",
    kingdomName: "پارسه",
    rank: "LEADER",
    powerScore: 1200,
    donatedGold: 0,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Bob joins alliance as MEMBER
  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("alliances").doc(alId), {
    memberUids: [ALICE, BOB],
    memberCount: 2,
    updatedAt: new Date(Date.now() - 1000),
  });
  joinBatch.set(bobDb.collection("alliances").doc(alId).collection("members").doc(BOB), {
    uid: BOB,
    allianceId: alId,
    displayName: "بابک",
    kingdomName: "سیستان",
    rank: "MEMBER",
    powerScore: 900,
    donatedGold: 0,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(joinBatch.commit());

  // Bob cannot self-promote
  await assertFails(
    bobDb.collection("alliances").doc(alId).collection("members").doc(BOB).update({
      rank: "LEADER",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Member can send chat; outsider Carol cannot read or send chat
  await assertSucceeds(
    bobDb.collection("alliances").doc(alId).collection("messages").doc("msg_1").set({
      allianceId: alId,
      senderUid: BOB,
      senderName: "بابک",
      senderRank: "MEMBER",
      text: "سلام هم‌رزمان",
      kind: "CHAT",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(carolDb.collection("alliances").doc(alId).collection("messages").get());

  // Resource help request create by Bob & fulfill by Alice
  await assertSucceeds(
    bobDb.collection("alliances").doc(alId).collection("requests").doc("req_1").set({
      allianceId: alId,
      requesterUid: BOB,
      requesterName: "بابک",
      resourceType: "GOLD",
      amountRequested: 100,
      amountFulfilled: 0,
      status: "OPEN",
      dateKey: "2026-12-31",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Requester cannot self-fulfill
  await assertFails(
    bobDb.collection("alliances").doc(alId).collection("requests").doc("req_1").update({
      amountFulfilled: 50,
      status: "OPEN",
      lastDonorUid: BOB,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Teammate Alice can fulfill
  await assertSucceeds(
    aliceDb.collection("alliances").doc(alId).collection("requests").doc("req_1").update({
      amountFulfilled: 50,
      status: "OPEN",
      lastDonorUid: ALICE,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Territories seed and alliance claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("territories").doc("persepolis_pass").set({
      nameFa: "تنگه پارسه",
      bonusFa: "+۱۰٪ مالیات",
      ownerAllianceId: "",
      ownerAllianceTag: "",
      ownerAllianceName: "بی‌طرف",
      defensePoints: 100,
      mapX: 52,
      mapY: 68,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("territories").limit(20).get());
  await assertFails(aliceDb.collection("territories").doc("fake_zone").set({
    nameFa: "جعلی",
    bonusFa: "هیچ",
    ownerAllianceId: "",
    ownerAllianceTag: "",
    ownerAllianceName: "بی‌طرف",
    defensePoints: 10,
    mapX: 1,
    mapY: 1,
    updatedAt: now,
  }));
});
