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
const ADMIN_UID = "admin_uid_789";
const ADMIN_EMAIL = "pappulalsuthar26@gmail.com";

const ALICE_MOBILE = "9876543210";
const ALICE_PLAYER_ID = "TC" + ALICE_MOBILE;
const BOB_MOBILE = "9123456780";
const BOB_PLAYER_ID = "TC" + BOB_MOBILE;

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatePayload(uid, mobile, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerUid: uid,
    playerId: "TC" + mobile,
    mobile,
    userName: "TapCoin Player",
    coins: 0,
    totalTaps: 0,
    blocked: false,
    lastCheckinDay: "",
    lastShareDay: "",
    milestoneClaimed: false,
    withdrawRequests: [],
    history: [],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any player or removed admin_wallet", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("players").get());
  await assertFails(unauthDb.collection("admin_wallet").doc("main").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("players")
      .doc(ALICE_PLAYER_ID)
      .set(validCreatePayload(ALICE_UID, ALICE_MOBILE))
  );
});

test("Authenticated owner: can create account, earn coins, cannot unblock self, and admin_wallet is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const aliceDoc = aliceDb.collection("users").doc(ALICE_UID).collection("players").doc(ALICE_PLAYER_ID);

  // Non-existent lookup returns clean miss
  await assertSucceeds(aliceDoc.get());

  // Cannot create account with blocked = true
  await assertFails(
    aliceDoc.set(validCreatePayload(ALICE_UID, ALICE_MOBILE, { blocked: true }))
  );

  // Create player doc succeeds
  await assertSucceeds(aliceDoc.set(validCreatePayload(ALICE_UID, ALICE_MOBILE)));

  // Earn 150 coins via taps
  await assertSucceeds(
    aliceDoc.update({
      coins: 150,
      totalTaps: 50,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Owner cannot modify blocked flag
  await assertFails(
    aliceDoc.update({
      blocked: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Deprecated admin_wallet path is always denied
  await assertFails(aliceDb.collection("admin_wallet").doc("main").get());
});

test("Verified admin can list players, block/delete users, and approve requests; spoofed admin rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("players")
      .doc(BOB_PLAYER_ID)
      .set(validCreatePayload(BOB_UID, BOB_MOBILE, { coins: 1000 }));
  });

  // Spoofed unverified admin rejected
  const spoofAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdminDb.collectionGroup("players").get());

  // Verified admin lists players, blocks Bob, and approves Bob's request
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collectionGroup("players").get());

  const bobDoc = adminDb.collection("users").doc(BOB_UID).collection("players").doc(BOB_PLAYER_ID);
  await assertSucceeds(
    bobDoc.update({
      blocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDoc.update({
      withdrawRequests: [
        {
          id: 1,
          playerId: BOB_PLAYER_ID,
          userName: "TapCoin Player",
          upi: "bob@upi",
          amountCoins: 1000,
          status: "APPROVED",
          time: "10:35",
        },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Blocked owner cannot write
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("players").doc(BOB_PLAYER_ID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin can delete player
  await assertSucceeds(bobDoc.delete());
});

test("Cross-user isolation: Alice cannot read or modify Bob's player doc", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("players")
      .doc(BOB_PLAYER_ID)
      .set(validCreatePayload(BOB_UID, BOB_MOBILE));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDocForAlice = aliceDb.collection("users").doc(BOB_UID).collection("players").doc(BOB_PLAYER_ID);

  await assertFails(bobDocForAlice.get());
  await assertFails(bobDocForAlice.update({ coins: 9999, updatedAt: new Date(Date.now() - 1000) }));
});

test("Download Task: owner can upload PENDING screenshot, cannot self-approve; admin can list and approve +100 Coins", async () => {
  const sampleScreenshot = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRof";
  const now = new Date(Date.now() - 3000);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const alicePlayerRef = aliceDb.collection("users").doc(ALICE_UID).collection("players").doc(ALICE_PLAYER_ID);
  await assertSucceeds(alicePlayerRef.set(validCreatePayload(ALICE_UID, ALICE_MOBILE)));

  const subRef = alicePlayerRef.collection("download_tasks").doc("dl_1");

  // Cannot create pre-approved or inflated reward
  await assertFails(
    subRef.set({
      ownerUid: ALICE_UID,
      playerId: ALICE_PLAYER_ID,
      mobile: ALICE_MOBILE,
      userName: "Alice",
      taskId: "app_download_100",
      taskTitle: "App Download करो - 100 Coin",
      rewardCoins: 100,
      screenshotDataUrl: sampleScreenshot,
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    subRef.set({
      ownerUid: ALICE_UID,
      playerId: ALICE_PLAYER_ID,
      mobile: ALICE_MOBILE,
      userName: "Alice",
      taskId: "app_download_100",
      taskTitle: "App Download करो - 100 Coin",
      rewardCoins: 5000,
      screenshotDataUrl: sampleScreenshot,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid PENDING screenshot submission succeeds
  await assertSucceeds(
    subRef.set({
      ownerUid: ALICE_UID,
      playerId: ALICE_PLAYER_ID,
      mobile: ALICE_MOBILE,
      userName: "Alice",
      taskId: "app_download_100",
      taskTitle: "App Download करो - 100 Coin",
      rewardCoins: 100,
      screenshotDataUrl: sampleScreenshot,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot self-approve
  await assertFails(
    subRef.update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user Bob cannot read Alice's submission
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("players").doc(ALICE_PLAYER_ID).collection("download_tasks").get()
  );

  // Verified Admin can list via collectionGroup and atomically approve +100 Coins
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collectionGroup("download_tasks").get());

  const approveTime = new Date(Date.now() - 1000);
  const approveBatch = adminDb.batch();
  approveBatch.update(
    adminDb.collection("users").doc(ALICE_UID).collection("players").doc(ALICE_PLAYER_ID).collection("download_tasks").doc("dl_1"),
    {
      status: "APPROVED",
      updatedAt: approveTime,
    }
  );
  approveBatch.update(
    adminDb.collection("users").doc(ALICE_UID).collection("players").doc(ALICE_PLAYER_ID),
    {
      coins: 100,
      history: [{ title: "App Download Task Approved (+100 Coins)", delta: 100, time: "10:40" }],
      updatedAt: approveTime,
    }
  );
  await assertSucceeds(approveBatch.commit());
});

test("Global Tasks: only verified Admin with 9166552595 or 9799671613 can create tasks; all signed-in users can read and submit matching proof", async () => {
  const now = new Date(Date.now() - 3000);
  const sampleScreenshot = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRof";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Regular user cannot create global task
  await assertFails(
    aliceDb.collection("tasks").doc("task_fake").set({
      taskType: "my",
      title: "Fake Task",
      priceRupees: 50,
      rewardCoins: 5000,
      createdByUid: ALICE_UID,
      adminMobile: "9166552595",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin with wrong mobile is rejected
  await assertFails(
    adminDb.collection("tasks").doc("task_bad_num").set({
      taskType: "my",
      title: "Wrong Admin Mobile",
      priceRupees: 10,
      rewardCoins: 1000,
      createdByUid: ADMIN_UID,
      adminMobile: "9999999999",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin with invalid taskType is rejected
  await assertFails(
    adminDb.collection("tasks").doc("task_bad_type").set({
      taskType: "other",
      title: "Bad Type",
      priceRupees: 10,
      rewardCoins: 1000,
      createdByUid: ADMIN_UID,
      adminMobile: "9166552595",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified Admin with 9166552595 and 9799671613 succeeds for both 'my' and 'shop' tasks
  await assertSucceeds(
    adminDb.collection("tasks").doc("task_insta_25").set({
      taskType: "my",
      title: "Instagram Follow करो",
      priceRupees: 25,
      rewardCoins: 2500,
      createdByUid: ADMIN_UID,
      adminMobile: "9166552595",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("tasks").doc("task_shop_20").set({
      taskType: "shop",
      title: "Sharma Kirana Offer",
      priceRupees: 20,
      rewardCoins: 2000,
      createdByUid: ADMIN_UID,
      adminMobile: "9799671613",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user Alice can read tasks
  await assertSucceeds(aliceDb.collection("tasks").where("active", "==", true).get());

  // Unauthenticated cannot read tasks
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tasks").get());

  // Alice creates player doc and submits proof for custom task_insta_25 (2500 Coins)
  const alicePlayerRef = aliceDb.collection("users").doc(ALICE_UID).collection("players").doc(ALICE_PLAYER_ID);
  await assertSucceeds(alicePlayerRef.set(validCreatePayload(ALICE_UID, ALICE_MOBILE)));

  // Spoofing higher reward than task's 2500 fails
  await assertFails(
    alicePlayerRef.collection("download_tasks").doc("dl_spoof").set({
      ownerUid: ALICE_UID,
      playerId: ALICE_PLAYER_ID,
      mobile: ALICE_MOBILE,
      userName: "Alice",
      taskId: "task_insta_25",
      taskTitle: "Instagram Follow करो",
      rewardCoins: 9999,
      screenshotDataUrl: sampleScreenshot,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Exact matching reward succeeds (custom task + default shop task)
  await assertSucceeds(
    alicePlayerRef.collection("download_tasks").doc("dl_custom").set({
      ownerUid: ALICE_UID,
      playerId: ALICE_PLAYER_ID,
      mobile: ALICE_MOBILE,
      userName: "Alice",
      taskId: "task_insta_25",
      taskTitle: "Instagram Follow करो",
      rewardCoins: 2500,
      screenshotDataUrl: sampleScreenshot,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alicePlayerRef.collection("download_tasks").doc("dl_shop_default").set({
      ownerUid: ALICE_UID,
      playerId: ALICE_PLAYER_ID,
      mobile: ALICE_MOBILE,
      userName: "Alice",
      taskId: "shop_sharma_kirana_15",
      taskTitle: "Sharma Kirana - Follow करो",
      rewardCoins: 1500,
      screenshotDataUrl: sampleScreenshot,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});
