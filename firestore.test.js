const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (msAgo = 2000) => new Date(Date.now() - msAgo);
const futureDate = () => new Date(Date.now() + 60000);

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

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("calorieLogs").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("habitChecks").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyCalorieGoal: 2000,
      dailyWorkoutMinutesGoal: 30,
      weeklyWorkoutsGoal: 5,
      voiceCoachEnabled: true,
      restTimerSeconds: 45,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: owner create, partial update, cross-user denial, and immutable guards", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyCalorieGoal: 2100,
      dailyWorkoutMinutesGoal: 30,
      weeklyWorkoutsGoal: 5,
      voiceCoachEnabled: true,
      restTimerSeconds: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      dailyCalorieGoal: 1950,
      voiceCoachEnabled: false,
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field & future timestamp & immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      dailyCalorieGoal: 2000,
      updatedAt: futureDate(),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Cross-user isolation & no user listing
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate() }));
  await assertFails(alice.collection("users").get());
});

test("Workout logs: owner create/list/delete, immutable logs, reject extra id field", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").set({
      userId: ALICE_UID,
      routineId: "morning_energizer",
      routineTitle: "Morning Energizer",
      category: "Full Body",
      durationSeconds: 900,
      caloriesBurned: 160,
      exercisesCompleted: 6,
      dateKey: "2026-12-23",
      createdAt: pastDate(),
    })
  );

  // List matches Kotlin repository unfiltered subcollection query
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("workoutLogs").get());

  // Reject update on workout log (immutable history)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").update({
      caloriesBurned: 999,
    })
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_2").set({
      id: "log_2",
      userId: ALICE_UID,
      routineId: "core_sculpt",
      routineTitle: "Core Sculpt",
      category: "Core",
      durationSeconds: 600,
      caloriesBurned: 110,
      exercisesCompleted: 5,
      dateKey: "2026-12-23",
      createdAt: pastDate(),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").delete()
  );
});

test("Calorie logs: valid meal & burn entries, dateKey query, bounds validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("calorieLogs").doc("cal_1").set({
      userId: ALICE_UID,
      entryType: "meal",
      title: "Greek Yogurt Berry Bowl",
      mealCategory: "breakfast",
      calories: 380,
      proteinGrams: 24,
      carbsGrams: 42,
      fatGrams: 11,
      dateKey: "2026-12-23",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("calorieLogs").doc("cal_1").update({
      calories: 410,
      updatedAt: pastDate(500),
    })
  );

  // List matches Kotlin repository
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("calorieLogs").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("calorieLogs").get());

  // Invalid enum and oversized calories rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("calorieLogs").doc("cal_bad").set({
      userId: ALICE_UID,
      entryType: "invalid",
      title: "Bad entry",
      mealCategory: "breakfast",
      calories: 50000,
      proteinGrams: 10,
      carbsGrams: 10,
      fatGrams: 10,
      dateKey: "2026-12-23",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Habits and habitChecks: owner CRUD, optional note omission, deterministic ID checks", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  // Optional note omitted (matches Kotlin .filterValues { it != null })
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("habits").doc("habit_water").set({
      userId: ALICE_UID,
      title: "Drink Water",
      category: "hydration",
      targetCount: 8,
      unit: "glasses",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Explicit null note must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("habits").doc("habit_null").set({
      userId: ALICE_UID,
      title: "Sleep Early",
      category: "sleep",
      targetCount: 1,
      unit: "done",
      note: null,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Habit check create & update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("habitChecks").doc("habit_water_2026-12-23").set({
      userId: ALICE_UID,
      habitId: "habit_water",
      dateKey: "2026-12-23",
      progressCount: 3,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("habitChecks").doc("habit_water_2026-12-23").update({
      progressCount: 8,
      completed: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user rejected
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("habitChecks").doc("habit_water_2026-12-23").get()
  );

  // Immutable habitId rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("habitChecks").doc("habit_water_2026-12-23").update({
      habitId: "other_habit",
      updatedAt: pastDate(500),
    })
  );
});

test("Daily activity (steps & water) and water reminder settings", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyCalorieGoal: 2000,
      dailyWorkoutMinutesGoal: 30,
      weeklyWorkoutsGoal: 5,
      voiceCoachEnabled: true,
      restTimerSeconds: 45,
      dailyStepsGoal: 10000,
      dailyWaterGoalGlasses: 8,
      waterReminderEnabled: true,
      waterReminderIntervalMinutes: 90,
      waterReminderStartHour: 8,
      waterReminderEndHour: 21,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("dailyActivity").doc("2026-12-23").set({
      userId: ALICE_UID,
      dateKey: "2026-12-23",
      stepsCount: 4520,
      waterGlasses: 4,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("dailyActivity").doc("2026-12-23").update({
      stepsCount: 6120,
      waterGlasses: 6,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("dailyActivity").get()
  );

  // Reject cross-user access & out-of-range values
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("dailyActivity").doc("2026-12-23").get()
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("dailyActivity").doc("2026-12-23").update({
      waterGlasses: 999,
      updatedAt: pastDate(500),
    })
  );
});

test("Sleep and wake-up reminder profile settings", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyCalorieGoal: 2000,
      dailyWorkoutMinutesGoal: 30,
      weeklyWorkoutsGoal: 5,
      voiceCoachEnabled: true,
      restTimerSeconds: 45,
      sleepReminderEnabled: true,
      sleepHour: 22,
      sleepMinute: 30,
      wakeReminderEnabled: true,
      wakeHour: 6,
      wakeMinute: 30,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      sleepHour: 23,
      wakeHour: 7,
      wakeMinute: 0,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      sleepHour: 25,
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      wakeMinute: 90,
      updatedAt: pastDate(500),
    })
  );
});
