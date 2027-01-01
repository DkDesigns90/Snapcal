const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const TODAY = "2026-12-29";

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

function makeValidProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Maya",
    dailyCalorieGoal: 2000,
    dailyWaterGoal: 8,
    dailyProteinGoal: 90,
    dailyCarbsGoal: 220,
    dailyFatGoal: 65,
    voiceReadoutEnabled: true,
    simpleModeEnabled: true,
    preferredGoal: "KEEP",
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeValidMeal(uid, ts) {
  return {
    userId: uid,
    dateKey: TODAY,
    mealType: "LUNCH",
    name: "Rice & Egg Bowl",
    simpleTip: "Good protein and steady energy.",
    calories: 420,
    proteinG: 18.5,
    carbsG: 52.0,
    fatG: 14.0,
    fiberG: 4.5,
    sugarG: 2.0,
    healthRating: "GOOD",
    portionLabel: "1 bowl (2 fists)",
    portionMultiplier: 1.0,
    source: "SCAN",
    foodEmoji: "🍚",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meals").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meals").doc("m1").set(makeValidMeal(ALICE_UID, ts))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(TODAY).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
});

test("Owner can create, read, and partially update profile; rejects invalid bounds & shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(makeValidProfile(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Valid partial update with health profile fields
  await assertSucceeds(
    profileRef.update({
      dailyCalorieGoal: 1850,
      dailyWaterGoal: 9,
      preferredGoal: "LOSE",
      currentWeightKg: 68.5,
      targetWeightKg: 63.0,
      healthProfileCompleted: true,
      ageYears: 34,
      heightCm: 168,
      biologicalSex: "FEMALE",
      activityLevel: "LIGHT",
      healthConditions: ["DIABETES", "VEG", "THYROID", "ACIDITY"],
      skinGoals: ["ACNE_OILY", "GLOW_AGING"],
      hairGoals: ["HAIR_FALL"],
      sleepHours: 7.5,
      stressLevel: "MEDIUM",
      aiHealthSummary: "Eat fresh veg protein, stay low on sugar, and walk 20 minutes daily.",
      aiLifestylePlan: "Sleep 7-8 hours, drink water regularly, and avoid deep-fried snacks for clearer skin and stronger hair.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid health age
  await assertFails(
    profileRef.update({
      ageYears: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid biologicalSex enum
  await assertFails(
    profileRef.update({
      biologicalSex: "INVALID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid stressLevel enum
  await assertFails(
    profileRef.update({
      stressLevel: "EXTREME",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid sleepHours
  await assertFails(
    profileRef.update({
      sleepHours: 24,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject oversized healthConditions list (> 16)
  await assertFails(
    profileRef.update({
      healthConditions: Array.from({ length: 17 }, (_, i) => `C${i}`),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject oversized skinGoals list (> 8)
  await assertFails(
    profileRef.update({
      skinGoals: ["S1", "S2", "S3", "S4", "S5", "S6", "S7", "S8", "S9"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      dailyCalorieGoal: 1900,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject shadow field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range calories
  await assertFails(
    profileRef.update({
      dailyCalorieGoal: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can CRUD meals and list own meals; rejects @DocumentId id key and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const mealRef = aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1");
  await assertSucceeds(mealRef.set(makeValidMeal(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("meals").get());

  // Valid filtered query matching client dateKey range
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .where("dateKey", ">=", "2026-12-23")
      .get()
  );

  // Valid partial update
  await assertSucceeds(
    mealRef.update({
      calories: 630,
      portionMultiplier: 1.5,
      portionLabel: "Large bowl",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid meal WITH compressed photo thumbnail AND wellness details
  const photoMealRef = aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_photo");
  await assertSucceeds(
    photoMealRef.set({
      ...makeValidMeal(ALICE_UID, created),
      imageBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBD",
      safetyVerdict: "GREAT",
      potentialIssues: ["High carb for low-sugar goal"],
      skinHairBenefit: "Protein helps support strong hair roots.",
      lifestyleTip: "Take a 10-minute easy walk after eating.",
      recipeNote: "Steamed rice, boiled eggs, light spices, minimal oil.",
    })
  );

  // Reject invalid safetyVerdict
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_bad_verdict").set({
      ...makeValidMeal(ALICE_UID, created),
      safetyVerdict: "UNKNOWN",
    })
  );

  // Reject oversized potentialIssues list (> 5)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_many_issues").set({
      ...makeValidMeal(ALICE_UID, created),
      potentialIssues: ["1", "2", "3", "4", "5", "6"],
    })
  );

  // Reject oversized imageBase64 (> 120000 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_big_img").set({
      ...makeValidMeal(ALICE_UID, created),
      imageBase64: "A".repeat(120001),
    })
  );

  // Reject non-string imageBase64
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_bad_img").set({
      ...makeValidMeal(ALICE_UID, created),
      imageBase64: 12345,
    })
  );

  // Reject extra `id` field
  const badMeal = { ...makeValidMeal(ALICE_UID, created), id: "meal_bad" };
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_bad").set(badMeal));

  // Cross-user denial
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").update({ calories: 0 })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").delete());

  // Owner delete succeeds
  await assertSucceeds(mealRef.delete());
  await assertSucceeds(photoMealRef.delete());
});

test("Daily logs & favorites enforce schema bounds and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(TODAY);
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      dateKey: TODAY,
      waterGlasses: 4,
      walkMinutes: 25,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    logRef.update({
      waterGlasses: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Mismatched dateKey fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc("2026-12-28").set({
      userId: ALICE_UID,
      dateKey: TODAY,
      waterGlasses: 2,
      walkMinutes: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Favorites with saved photo thumbnail
  const favRef = aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_1");
  await assertSucceeds(
    favRef.set({
      userId: ALICE_UID,
      name: "Banana",
      calories: 105,
      proteinG: 1.3,
      carbsG: 27.0,
      fatG: 0.4,
      healthRating: "GOOD",
      portionLabel: "1 medium",
      foodEmoji: "🍌",
      imageBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBD",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("fav_big").set({
      userId: ALICE_UID,
      name: "Big Photo",
      calories: 100,
      proteinG: 1.0,
      carbsG: 10.0,
      fatG: 1.0,
      healthRating: "GOOD",
      portionLabel: "1 cup",
      foodEmoji: "🍲",
      imageBase64: "B".repeat(120001),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertSucceeds(favRef.delete());
});
