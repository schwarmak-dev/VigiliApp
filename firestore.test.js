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
const CHARLIE_UID = "charlie_uid_789";
const ADMIN_EMAIL = "srmakvtuber@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("public_profiles").where("isPublic", "==", true).get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "community").get());
  await assertFails(unauth.collection("ritual_services").where("status", "==", "active").get());
  await assertFails(unauth.collection("direct_messages").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("reports").get());
  await assertFails(unauth.collection("verifications").get());
  await assertFails(unauth.collection("admins").doc(ALICE_UID).get());
});

test("Private users isolate PII email to owner or admin only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  const ts = pastDate();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      alias: "alice_moon",
      role: "client",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner & verified admin can read
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).get());

  // Other user & unverified spoofed admin cannot read or list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(spoofAdminDb.collection("users").doc(ALICE_UID).get());

  // Cannot inject @DocumentId 'id' or future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      alias: "bob_tarot",
      role: "client",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      alias: "bob_tarot",
      role: "client",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});

test("Public profiles allow aligned directory query and block self-verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate();

  // Cannot create profile pre-verified
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "alice_bruja",
      role: "practitioner",
      verificationStatus: "verified",
      isPublic: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid creation
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "alice_bruja",
      bio: "Lecturas conscientes",
      practice: "Tarot",
      role: "practitioner",
      verificationStatus: "none",
      isPublic: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Aligned list succeeds; unfiltered list fails
  await assertSucceeds(bobDb.collection("public_profiles").where("isPublic", "==", true).get());
  await assertFails(bobDb.collection("public_profiles").get());

  // Owner cannot self-verify via update
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      verificationStatus: "verified",
      updatedAt: pastDate(1000),
    })
  );

  // Owner can request pending verification
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      verificationStatus: "pending",
      verificationSpecialty: "Tarot evolutivo",
      verificationNote: "5 años acompañando procesos",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can verify
  await assertSucceeds(
    adminDb.collection("public_profiles").doc(ALICE_UID).update({
      verificationStatus: "verified",
      verificationNote: "Aprobado por moderación",
      verifiedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Owner can update provider availability with valid bounds
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      acceptingBookings: true,
      availabilityDays: [1, 3, 5],
      availabilityStart: 18,
      availabilityEnd: 21,
      availabilityNote: "Cupos online hora Chile",
      availabilitySummary: "Lun, Mié, Vie · 18:00–21:00",
      updatedAt: pastDate(200),
    })
  );

  // Invalid hour range (end <= start) and non-owner update are denied
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      availabilityStart: 20,
      availabilityEnd: 18,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      acceptingBookings: false,
      updatedAt: pastDate(100),
    })
  );

  // Shadow update with extra field is rejected
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Nueva bio",
      isAdmin: true,
      updatedAt: pastDate(100),
    })
  );
});

test("Posts and ritual services enforce ownership and aligned listing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorAlias: "alice_bruja",
      category: "Rituales",
      content: "Nota lunar de prueba.",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "community").get());
  await assertFails(bobDb.collection("posts").get());
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Editado ajeno",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("ritual_services").doc("svc_1").set({
      practitionerId: ALICE_UID,
      practitionerAlias: "alice_bruja",
      practitionerPractice: "Mentoría",
      title: "Mentoría de tarot inicial",
      ritualType: "Mentoría",
      description: "Sesión guiada de 60 minutos.",
      priceClp: 35000,
      durationMinutes: 60,
      modality: "Online",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("ritual_services").where("status", "==", "active").get());
  await assertFails(bobDb.collection("ritual_services").get());
  await assertFails(bobDb.collection("ritual_services").doc("svc_1").delete());
});

test("Ritual requests enforce client/practitioner scoping and status protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("ritual_services").doc("svc_1").set({
      practitionerId: ALICE_UID,
      practitionerAlias: "alice_bruja",
      title: "Lectura completa",
      ritualType: "Lectura",
      priceClp: 25000,
      durationMinutes: 45,
      modality: "Online",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Bob hires Alice's service
  await assertSucceeds(
    bobDb.collection("ritual_requests").doc("req_1").set({
      serviceId: "svc_1",
      serviceTitle: "Lectura completa",
      ritualType: "Lectura",
      practitionerId: ALICE_UID,
      practitionerAlias: "alice_bruja",
      clientId: BOB_UID,
      clientAlias: "bob_cliente",
      priceClp: 25000,
      note: "Disponible en la tarde",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Scoped queries succeed for client & practitioner; Charlie denied
  await assertSucceeds(bobDb.collection("ritual_requests").where("clientId", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("ritual_requests").where("practitionerId", "==", ALICE_UID).get());
  await assertFails(charlieDb.collection("ritual_requests").doc("req_1").get());
  await assertFails(charlieDb.collection("ritual_requests").get());

  // Practitioner accepts and then completes; terminal status locks further non-admin edits
  await assertSucceeds(
    aliceDb.collection("ritual_requests").doc("req_1").update({
      status: "completed",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("ritual_requests").doc("req_1").update({
      status: "pending",
      updatedAt: pastDate(100),
    })
  );
});

test("Direct messages are strictly scoped to the two participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("direct_messages").doc("dm_1").set({
      conversationKey: `${ALICE_UID}__${BOB_UID}`,
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      recipientId: BOB_UID,
      senderAlias: "alice_bruja",
      content: "Hola Bob, confirmemos horario.",
      readByRecipient: false,
      createdAt: ts,
    })
  );

  // Participant queries succeed; outsider denied
  await assertSucceeds(
    bobDb.collection("direct_messages").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(charlieDb.collection("direct_messages").doc("dm_1").get());
  await assertFails(
    charlieDb.collection("direct_messages").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Recipient can mark read; sender can edit content; outsider cannot
  await assertSucceeds(
    bobDb.collection("direct_messages").doc("dm_1").update({ readByRecipient: true })
  );
  await assertSucceeds(
    aliceDb.collection("direct_messages").doc("dm_1").update({
      content: "Hola Bob, confirmemos el viernes.",
      editedAt: pastDate(200),
    })
  );
  await assertFails(
    bobDb.collection("direct_messages").doc("dm_1").update({
      content: "Alterado por receptor",
      editedAt: pastDate(100),
    })
  );
});

test("Reports and verifications are strictly admin-only for listing and review", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("real_admin_uid", { email: "other@example.com", email_verified: true })
    .firestore();
  const ts = pastDate();

  // Seed real_admin_uid in /admins (cannot be written from client!)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc("real_admin_uid").set({ active: true });
  });

  // Client cannot self-promote to /admins
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ active: true }));

  // Alice files a report
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      reporterAlias: "alice_bruja",
      targetType: "post",
      targetId: "post_99",
      reason: "Spam o fuera de lugar",
      details: "Enlace sospechoso",
      status: "pending",
      createdAt: ts,
    })
  );

  // Alice can read her own report, Bob & Alice cannot list or resolve
  await assertSucceeds(aliceDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "dismissed",
      resolutionNote: "Intento propio",
      resolvedByUid: ALICE_UID,
      resolvedAt: pastDate(100),
    })
  );

  // Admin can list and resolve
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "actioned",
      resolutionNote: "Contenido retirado",
      resolvedByUid: "real_admin_uid",
      resolvedAt: pastDate(100),
    })
  );

  // Verification workflow: Alice submits pending only; cannot self-approve or list
  await assertFails(
    aliceDb.collection("verifications").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "alice_bruja",
      specialty: "Tarot",
      note: "Self approve attempt",
      status: "verified",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("verifications").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "alice_bruja",
      specialty: "Tarot",
      note: "5 años de experiencia",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("verifications").get());
  await assertFails(bobDb.collection("verifications").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("verifications").get());
  await assertSucceeds(
    adminDb.collection("verifications").doc(ALICE_UID).update({
      status: "verified",
      reviewNote: "Documentación validada",
      reviewedByUid: "real_admin_uid",
      reviewedAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
});

test("Likes, comments, groups, blockedUsers, and fcmTokens enforce proper access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Post with imageUris
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_img").set({
      authorId: ALICE_UID,
      authorAlias: "alice_bruja",
      category: "Rituales",
      content: "Altar listo",
      imageUris: ["https://firebasestorage.googleapis.com/v0/b/demo/o/altar.jpg"],
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Likes: Bob likes as himself, cannot spoof Alice
  await assertSucceeds(
    bobDb.collection("posts").doc("post_img").collection("likes").doc(BOB_UID).set({
      postId: "post_img",
      userId: BOB_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_img").collection("likes").doc(ALICE_UID).set({
      postId: "post_img",
      userId: ALICE_UID,
      createdAt: ts,
    })
  );

  // Comments: Bob creates, cannot delete Alice's
  await assertSucceeds(
    bobDb.collection("posts").doc("post_img").collection("comments").doc("c1").set({
      postId: "post_img",
      authorId: BOB_UID,
      authorAlias: "bob_tarot",
      content: "Hermoso altar",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_img").collection("comments").doc("c1").delete()
  );

  // Groups & messages
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      name: "Círculo Herbal",
      description: "Recetas seguras",
      focus: "Herbolaria",
      isApprovalRequired: false,
      adminId: ALICE_UID,
      adminAlias: "alice_bruja",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("groups").where("visibility", "==", "community").get());
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").collection("messages").doc("gm1").set({
      groupId: "grp_1",
      senderId: BOB_UID,
      senderAlias: "bob_tarot",
      content: "Hola grupo",
      isPinned: false,
      createdAt: ts,
    })
  );
  // Group admin can pin, non-admin cannot edit Bob's content
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").collection("messages").doc("gm1").update({
      isPinned: true,
    })
  );
  await assertFails(
    aliceDb.collection("groups").doc("grp_1").collection("messages").doc("gm1").update({
      content: "Alterado",
    })
  );

  // Blocked users & FCM tokens are strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(BOB_UID).set({
      blockedId: BOB_UID,
      alias: "bob_tarot",
      practice: "",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_abc1234567").set({
      token: "fcm_token_value_1234567890",
      platform: "android",
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_abc1234567").get()
  );
});

test("Voice-only direct and group messages validate audioUri and audioDurationMs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Valid audio-only DM
  await assertSucceeds(
    aliceDb.collection("direct_messages").doc("dm_audio_1").set({
      conversationKey: `${ALICE_UID}__${BOB_UID}`,
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      recipientId: BOB_UID,
      senderAlias: "alice_bruja",
      content: "",
      audioUri: "https://firebasestorage.googleapis.com/v0/b/demo/o/voice_1.m4a",
      audioDurationMs: 12500,
      readByRecipient: false,
      createdAt: ts,
    })
  );

  // Reject DM with excessive duration (> 180000 ms)
  await assertFails(
    aliceDb.collection("direct_messages").doc("dm_audio_bad").set({
      conversationKey: `${ALICE_UID}__${BOB_UID}`,
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      recipientId: BOB_UID,
      senderAlias: "alice_bruja",
      content: "",
      audioUri: "https://firebasestorage.googleapis.com/v0/b/demo/o/voice_long.m4a",
      audioDurationMs: 250000,
      readByRecipient: false,
      createdAt: ts,
    })
  );

  // Setup group and verify valid audio-only group message + invalid duration rejection
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_audio").set({
      name: "Círculo Vocal",
      description: "Notas de voz",
      focus: "Tarot",
      isApprovalRequired: false,
      adminId: ALICE_UID,
      adminAlias: "alice_bruja",
      visibility: "community",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("groups").doc("grp_audio").collection("messages").doc("gm_audio_1").set({
      groupId: "grp_audio",
      senderId: BOB_UID,
      senderAlias: "bob_tarot",
      content: "",
      audioUri: "https://firebasestorage.googleapis.com/v0/b/demo/o/voice_g1.m4a",
      audioDurationMs: 8400,
      isPinned: false,
      createdAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("groups").doc("grp_audio").collection("messages").doc("gm_audio_bad").set({
      groupId: "grp_audio",
      senderId: BOB_UID,
      senderAlias: "bob_tarot",
      content: "",
      audioUri: "https://firebasestorage.googleapis.com/v0/b/demo/o/voice_gbad.m4a",
      audioDurationMs: 185000,
      isPinned: false,
      createdAt: ts,
    })
  );
});
