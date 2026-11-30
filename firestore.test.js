const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mv_123";
const BOB_UID = "bob_mv_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validProfilePayload(uid) {
  const ts = pastTime(10000);
  return {
    userId: uid,
    name: "Mariana",
    sex: "FEMALE",
    age: 32,
    heightCm: 165,
    weightKg: 64.5,
    fitnessLevel: "BEGINNER",
    goal: "POSTPARTUM_RECOVERY",
    postpartumFilterEnabled: true,
    deliveryType: "CESAREAN",
    monthsPostpartum: 5,
    diastasisProtectionLevel: "STRICT_PROTECTIVE",
    cSectionScarSensitivity: true,
    notes: "Cesarea ha 5 meses, foco em protecao da linha alba",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validEquipmentPayload(uid) {
  const ts = pastTime(10000);
  return {
    userId: uid,
    selectedIds: ["multistation_athletic", "pulley_accessories", "dumbbells", "treadmill"],
    customItems: ["Caneleiras 3kg"],
    maxDumbbellKg: 14,
    gymNotes: "Torre Athletic Dinamic 4 estacoes",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWorkoutPayload(uid, profileId = "prof_1") {
  const ts = pastTime(10000);
  return {
    userId: uid,
    profileId,
    profileName: "Mariana",
    profileSex: "FEMALE",
    postpartumSafeApplied: true,
    title: "Superiores & Postura Segura",
    focus: "Superiores e Postura",
    durationMinutes: 40,
    intensity: "MODERATE",
    safetySummary: "Filtro anti-diastase ativo: sem flexao de tronco ou Valsalva.",
    blockedPatterns: ["Abdominal tradicional", "Prancha frontal completa"],
    exercises: [
      {
        exerciseId: "ex_1",
        name: "Remada Baixa Sentada na Polia",
        phase: "MAIN",
        equipmentName: "Estacao Multifuncional (Polia Baixa)",
        equipmentKey: "multistation_athletic",
        sets: 3,
        reps: "12",
        restSeconds: 60,
        suggestedLoad: "15 kg",
        primaryMuscles: ["lats", "mid_back"],
        secondaryMuscles: ["biceps", "transverse_abdominis"],
        movementPattern: "cable_row",
        executionSteps: ["Sente-se ereta com joelhos semiflexionados", "Puxe o triangulo ao umbigo"],
        postureCues: ["Ombros longe das orelhas", "Coluna neutra"],
        muscleActivationCue: "Aproxime as escapulas ao puxar",
        breathingCue: "Expire durante a puxada ativando o transverso",
        mistakesToAvoid: ["Arredondar a lombar"],
        postpartumSafetyNote: "Posicao sentada neutra evita pressao na linha alba.",
        safetyVerified: true,
      },
    ],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSessionPayload(uid, profileId = "prof_1", workoutId = "wk_1") {
  const ts = pastTime(10000);
  return {
    userId: uid,
    profileId,
    profileName: "Mariana",
    workoutId,
    workoutTitle: "Superiores & Postura Segura",
    durationMinutes: 38,
    completedSets: 12,
    totalVolumeKg: 1240.0,
    perceivedExertion: 7,
    postpartumFilterUsed: true,
    abdominalComfortStatus: "COMFORTABLE",
    sessionNotes: "Otimo controle respiratorio",
    exerciseLogs: [
      {
        exerciseName: "Remada Baixa Sentada na Polia",
        completedSets: 3,
        maxLoadKg: 15.0,
      },
    ],
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_1").set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_1").set(validWorkoutPayload(ALICE_UID))
  );
});

test("Owner can CRUD StudentProfile; rejects ghost field, extra @DocumentId id, future timestamp, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_1");
  await assertSucceeds(ref.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("profiles").get());

  // Partial update allowed
  await assertSucceeds(
    ref.update({
      weightKg: 63.8,
      monthsPostpartum: 6,
      updatedAt: pastTime(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ref.update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Reject ghost field / @DocumentId id on fresh create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_2").set({
      ...validProfilePayload(ALICE_UID),
      id: "prof_2",
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_3").set({
      ...validProfilePayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_1").update({
      name: "Hijacked",
      updatedAt: pastTime(1000),
    })
  );
});

test("Owner can create and update GymEquipmentConfig; rejects cross-user and invalid payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("gymEquipment").doc("condo_gym");

  await assertSucceeds(ref.set(validEquipmentPayload(ALICE_UID)));
  await assertSucceeds(
    ref.update({
      selectedIds: ["multistation_athletic", "leg_press", "leg_extension", "dumbbells"],
      customEquipment: [
        {
          id: "custom_hack_1",
          name: "Hack Squat 45°",
          category: "Pernas & Glúteos",
          recognitionTip: "Máquina inclinada com encosto acolchoado para costas e plataforma de pés.",
          capabilities: ["Agachamento guiado com apoio lombar"],
          postpartumNote: "Usar carga leve e expirar na subida para proteger a linha alba.",
        },
      ],
      maxDumbbellKg: 16,
      updatedAt: pastTime(1000),
    })
  );

  // Reject out-of-range dumbbell weight
  await assertFails(
    ref.update({
      maxDumbbellKg: 999,
      updatedAt: pastTime(1000),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("gymEquipment").doc("condo_gym").get());
});

test("Owner can create, list, and swap exercise in WorkoutPlan; rejects cross-user and profileId tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_1");

  await assertSucceeds(ref.set(validWorkoutPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workouts").get());

  // Swap exercise via partial update
  await assertSucceeds(
    ref.update({
      exercises: validWorkoutPayload(ALICE_UID).exercises,
      updatedAt: pastTime(1000),
    })
  );

  // Reject mutating immutable profileId
  await assertFails(
    ref.update({
      profileId: "other_profile",
      updatedAt: pastTime(1000),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").doc("wk_1").get());
});

test("Owner can create and list WorkoutSessionLog; rejects invalid RPE and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1");

  await assertSucceeds(ref.set(validSessionPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());

  // Reject RPE out of range 1..10
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_bad").set({
      ...validSessionPayload(ALICE_UID),
      perceivedExertion: 15,
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
});
