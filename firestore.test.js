const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ORG_A_UID = "org_alice_123";
const ORG_B_UID = "org_bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validVolunteerPayload(ownerUid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    ownerUid,
    firstName: "Amira",
    phoneNumber: "+1 555 234 5678",
    availabilityDays: ["Sat", "Sun"],
    availabilityTimes: ["Morning"],
    skills: ["Event Setup", "Outreach"],
    status: "PENDING",
    whatsappShared: false,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write organizations or volunteers", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("organizations").doc(ORG_A_UID).get());
  await assertFails(
    unauthDb
      .collection("organizations")
      .doc(ORG_A_UID)
      .collection("volunteers")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("organizations")
      .doc(ORG_A_UID)
      .collection("volunteers")
      .doc("vol_1")
      .set(validVolunteerPayload(ORG_A_UID))
  );
});

test("Organization profile: owner create, read, partial update; list and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ORG_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(ORG_B_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("organizations").doc(ORG_A_UID).set({
      ownerUid: ORG_A_UID,
      orgName: "Oakside Community Garden",
      coordinatorWhatsApp: "+1 555 890 1234",
      whatsappGroupName: "Oakside Volunteers",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("organizations").doc(ORG_A_UID).get());
  await assertFails(aliceDb.collection("organizations").get());
  await assertFails(bobDb.collection("organizations").doc(ORG_A_UID).get());

  await assertSucceeds(
    aliceDb.collection("organizations").doc(ORG_A_UID).update({
      coordinatorWhatsApp: "+1 555 111 2222",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("organizations").doc(ORG_A_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Volunteer create, list, status update, WhatsApp share flag, and delete mirror Kotlin repository", async () => {
  const aliceDb = testEnv.authenticatedContext(ORG_A_UID).firestore();
  const volRef = aliceDb
    .collection("organizations")
    .doc(ORG_A_UID)
    .collection("volunteers")
    .doc("vol_1");

  // Exact Kotlin create payload (no @DocumentId id field, firstName only)
  await assertSucceeds(volRef.set(validVolunteerPayload(ORG_A_UID)));

  // Optional notes omitted or valid string
  const vol2Ref = aliceDb
    .collection("organizations")
    .doc(ORG_A_UID)
    .collection("volunteers")
    .doc("vol_2");
  await assertSucceeds(
    vol2Ref.set(
      validVolunteerPayload(ORG_A_UID, {
        firstName: "Mateo",
        notes: "Happy to bring gardening gloves",
      })
    )
  );

  // Query matches repository orderBy("createdAt", DESC)
  await assertSucceeds(
    aliceDb
      .collection("organizations")
      .doc(ORG_A_UID)
      .collection("volunteers")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Action: mark WhatsApp shared
  await assertSucceeds(
    volRef.update({
      whatsappShared: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: progress status
  await assertSucceeds(
    volRef.update({
      status: "ADDED_TO_GROUP",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds for owner
  await assertSucceeds(vol2Ref.delete());
});

test("Volunteer security bounds reject invalid payloads, shadow fields, future timestamps, and cross-org access", async () => {
  const aliceDb = testEnv.authenticatedContext(ORG_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(ORG_B_UID).firestore();
  const aliceCol = aliceDb
    .collection("organizations")
    .doc(ORG_A_UID)
    .collection("volunteers");

  // Reject ghost/extra `id` field
  await assertFails(
    aliceCol.doc("bad_id_field").set(
      validVolunteerPayload(ORG_A_UID, { id: "bad_id_field" })
    )
  );

  // Reject starting with non-PENDING status
  await assertFails(
    aliceCol.doc("bad_status").set(
      validVolunteerPayload(ORG_A_UID, { status: "ADDED_TO_GROUP" })
    )
  );

  // Reject empty availability (both days and times empty)
  await assertFails(
    aliceCol.doc("no_avail").set(
      validVolunteerPayload(ORG_A_UID, {
        availabilityDays: [],
        availabilityTimes: [],
      })
    )
  );

  // Reject future timestamp
  await assertFails(
    aliceCol.doc("future_ts").set(
      validVolunteerPayload(ORG_A_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Reject null optional notes (Kotlin strips nulls via filterValues)
  await assertFails(
    aliceCol.doc("null_notes").set(
      validVolunteerPayload(ORG_A_UID, { notes: null })
    )
  );

  // Create valid doc as Alice, then verify Bob cannot read/update/delete it
  await assertSucceeds(aliceCol.doc("vol_alice").set(validVolunteerPayload(ORG_A_UID)));
  const bobAliceRef = bobDb
    .collection("organizations")
    .doc(ORG_A_UID)
    .collection("volunteers")
    .doc("vol_alice");
  await assertFails(bobAliceRef.get());
  await assertFails(
    bobDb
      .collection("organizations")
      .doc(ORG_A_UID)
      .collection("volunteers")
      .get()
  );
  await assertFails(
    bobAliceRef.update({
      status: "REVIEWED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobAliceRef.delete());

  // Reject shadow/ghost field on update
  await assertFails(
    aliceCol.doc("vol_alice").update({
      firstName: "Hijack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
