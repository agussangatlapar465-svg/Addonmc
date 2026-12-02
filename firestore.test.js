const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_craft_123";
const BOB_UID = "bob_craft_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function buildCustomAddonPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    name: "Pedang Zamrud Kustom",
    description: "Pedang bertenaga zamrud untuk bertahan hidup.",
    addonType: "ITEM",
    identifier: "custom:emerald_blade",
    displayName: "Emerald Blade",
    versionLabel: "1.21.0",
    colorTheme: "EMERALD",
    primaryStat: 14,
    secondaryStat: 1800,
    tertiaryStat: 1,
    recipePreset: "SWORD",
    ingredientId: "minecraft:emerald",
    exportCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildSavedPackPayload(userId, packId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    packId,
    packName: "Emerald Relics Pack",
    category: "Senjata",
    mcVersion: "1.21+",
    favorite: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write custom_addons or saved_packs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("custom_addons").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("custom_addons")
      .doc("addon_1")
      .set(buildCustomAddonPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_packs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_packs")
      .doc("pack_1")
      .set(buildSavedPackPayload(ALICE_UID, "pack_1"))
  );
});

test("Owner can create, list, partial update, increment exportCount, and delete custom_addons", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const addonsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("custom_addons");

  await assertSucceeds(
    addonsRef.doc("addon_emerald").set(buildCustomAddonPayload(ALICE_UID))
  );

  // List subcollection (even when empty or populated) succeeds for owner
  await assertSucceeds(addonsRef.get());

  // Partial update of editable fields succeeds
  await assertSucceeds(
    addonsRef.doc("addon_emerald").update({
      name: "Pedang Zamrud Super",
      primaryStat: 22,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Increment exportCount by 1 succeeds
  await assertSucceeds(
    addonsRef.doc("addon_emerald").update({
      exportCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject jumping exportCount by +5
  await assertFails(
    addonsRef.doc("addon_emerald").update({
      exportCount: 6,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject mutating createdAt or userId
  await assertFails(
    addonsRef.doc("addon_emerald").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    addonsRef.doc("addon_emerald").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    addonsRef
      .doc("addon_extra")
      .set(buildCustomAddonPayload(ALICE_UID, { id: "addon_extra" }))
  );

  // Reject invalid identifier format or future timestamp
  await assertFails(
    addonsRef
      .doc("addon_bad_id")
      .set(buildCustomAddonPayload(ALICE_UID, { identifier: "INVALID SPACE!" }))
  );
  await assertFails(
    addonsRef
      .doc("addon_future")
      .set(
        buildCustomAddonPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Delete succeeds for owner
  await assertSucceeds(addonsRef.doc("addon_emerald").delete());
});

test("Cross-user access to custom_addons and saved_packs is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobDb = context.firestore();
    await bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("custom_addons")
      .doc("bob_addon")
      .set(buildCustomAddonPayload(BOB_UID));
    await bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("saved_packs")
      .doc("emerald_relics")
      .set(buildSavedPackPayload(BOB_UID, "emerald_relics"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("custom_addons").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("custom_addons")
      .doc("bob_addon")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("custom_addons")
      .doc("bob_addon")
      .update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("saved_packs")
      .doc("emerald_relics")
      .delete()
  );
});

test("Owner can bookmark, record export timestamp, and remove saved_packs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const savedRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saved_packs");

  await assertSucceeds(
    savedRef
      .doc("emerald_relics")
      .set(buildSavedPackPayload(ALICE_UID, "emerald_relics"))
  );

  await assertSucceeds(savedRef.get());

  // Update favorite and optional exportedAt
  await assertSucceeds(
    savedRef.doc("emerald_relics").update({
      favorite: false,
      exportedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mismatched packId vs document ID
  await assertFails(
    savedRef
      .doc("wrong_id")
      .set(buildSavedPackPayload(ALICE_UID, "emerald_relics"))
  );

  await assertSucceeds(savedRef.doc("emerald_relics").delete());
});
