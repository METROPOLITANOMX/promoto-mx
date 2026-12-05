const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pilot_1";
const BOB_UID = "bob_pilot_2";
const ADMIN_UID = "admin_user_0";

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

test("Unauthenticated users are denied across all mx_v2 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("mx_v2_users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("mx_v2_salas")
      .where("roomPublic", "==", true)
      .get()
  );
  await assertFails(
    unauthDb
      .collection("mx_v2_ranking_mundial")
      .where("publicEntry", "==", true)
      .get()
  );
  await assertFails(
    unauthDb.collection("mx_v2_config").doc("global").get()
  );
});

test("Pilot profile: owner create, partial update, cross-user denial & shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Valid create (no @DocumentId id field, role=PILOT)
  await assertSucceeds(
    aliceDb.collection("mx_v2_users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nombre: "RICHI",
      dorsal: 1,
      colorHex: "#FF6600",
      secondaryColorHex: "#FFFFFF",
      modalidad: "MX",
      circuitoId: "metropolitano",
      tourCompleted: true,
      role: "PILOT",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("mx_v2_users").doc(ALICE_UID).update({
      dorsal: 22,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject role escalation or shadow ghost field
  await assertFails(
    aliceDb.collection("mx_v2_users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("mx_v2_users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or update Alice's profile
  await assertFails(bobDb.collection("mx_v2_users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("mx_v2_users").doc(ALICE_UID).update({
      nombre: "HACKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User garage subcollections (setups, lipos, sessions): owner CRUD & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("mx_v2_users")
      .doc(ALICE_UID)
      .collection("setups")
      .doc("setup_1")
      .set({
        userId: ALICE_UID,
        bikeId: "bike_1",
        name: "Arcilla Seca",
        circuitoId: "metropolitano",
        clima: "Soleado 24C",
        modalidad: "MX",
        forkOil: "35wt",
        leanBarsMm: 14.5,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("mx_v2_users")
      .doc(ALICE_UID)
      .collection("lipos")
      .doc("lipo_1")
      .set({
        userId: ALICE_UID,
        label: "LiPo #1 GensAce",
        capacityMah: 5000,
        cells: 2,
        cycles: 12,
        dropOffLap: 9,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("mx_v2_users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        circuitoId: "metropolitano",
        circuitoNombre: "Metropolitano MX",
        cuerdaMetros: 180,
        mode: "libre",
        modalidad: "MX",
        bestLapMs: 18420,
        crashesCount: 1,
        lapTimesMs: [19500, 18420],
        lapOutOfTime: [false, false],
        crashSectorsPct: [42],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // List own setups
  await assertSucceeds(
    aliceDb.collection("mx_v2_users").doc(ALICE_UID).collection("setups").get()
  );

  // Bob denied from Alice's setups
  await assertFails(
    bobDb.collection("mx_v2_users").doc(ALICE_UID).collection("setups").get()
  );
});

test("Race room & filtered queries: director creates, pilot joins, unfiltered list fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("mx_v2_salas").doc("metropolitano").set({
      directorUid: ALICE_UID,
      roomPublic: true,
      nombre: "Metropolitano MX",
      cuerdaMetros: 180,
      perfilTrazado: "0-25% Curva 1 | 25-55% Dubbies",
      estado: "entrenamiento",
      modo: "libre",
      duracionSegundos: 0,
      bandera: "verde",
      zonaTop: 15,
      zonaBottom: 85,
      zonaLeft: 10,
      zonaRight: 90,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered room query succeeds
  await assertSucceeds(
    bobDb.collection("mx_v2_salas").where("roomPublic", "==", true).get()
  );

  // Unfiltered list query on mx_v2_salas fails
  await assertFails(bobDb.collection("mx_v2_salas").get());

  // Bob joins room under his own pilotoUid
  await assertSucceeds(
    bobDb
      .collection("mx_v2_salas")
      .doc("metropolitano")
      .collection("pilotos")
      .doc(BOB_UID)
      .set({
        userId: BOB_UID,
        roomPublic: true,
        nombre: "BOB",
        dorsal: 44,
        colorHex: "#00D2FF",
        modalidad: "SM",
        lapsCount: 0,
        crashes: 0,
        lives: 3,
        streak: 0,
        radioLocked: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Bob cannot hijack directorUid or flags on room
  await assertFails(
    bobDb.collection("mx_v2_salas").doc("metropolitano").update({
      bandera: "amarilla",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Shared daily Jefa quota increments by +1 only and blocks arbitrary jumps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("mx_v2_jefa_quota").doc("2026-12-05").set({
      userId: ALICE_UID,
      dateKey: "2026-12-05",
      usedCount: 0,
      dailyLimit: 15,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can increment by exactly +1
  await assertSucceeds(
    bobDb.collection("mx_v2_jefa_quota").doc("2026-12-05").update({
      userId: BOB_UID,
      usedCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot reset count or change dailyLimit
  await assertFails(
    bobDb.collection("mx_v2_jefa_quota").doc("2026-12-05").update({
      userId: BOB_UID,
      usedCount: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("mx_v2_jefa_quota").doc("2026-12-05").update({
      userId: BOB_UID,
      usedCount: 2,
      dailyLimit: 999,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Admin email spoofing rejected when email_verified is false; verified admin succeeds", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "richibikergsx@gmail.com",
      email_verified: false,
    })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "richibikergsx@gmail.com",
      email_verified: true,
    })
    .firestore();
  const ts = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("mx_v2_config").doc("global").set({
      jefaLimiteDiario: 15,
      officialCircuitName: "Metropolitano MX",
      officialCircuitLengthM: 185,
      officialCircuitProfile: "0-25% Curva 1",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertFails(
    spoofedAdminDb.collection("mx_v2_config").doc("global").update({
      jefaLimiteDiario: 50,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    realAdminDb.collection("mx_v2_config").doc("global").update({
      jefaLimiteDiario: 30,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
