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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "putyourfacewhereitbelongs@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write forum collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("forum_posts").where("status", "==", "approved").get()
  );
  await assertFails(
    unauthDb.collection("forum_posts").doc("post_1").set({
      authorUid: ALICE_UID,
      authorName: "Anonymous",
      body: "Hello",
      status: "pending",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(unauthDb.collection("forum_meta").doc("config").get());
});

test("Authenticated user creates pending post; cannot self-approve or spoof author", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTime();

  await assertSucceeds(
    aliceDb.collection("forum_posts").doc("post_1").set({
      authorUid: ALICE_UID,
      authorName: "Anonymous",
      body: "Heavy traffic on Keith St near Exit 25.",
      status: "pending",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-approve
  await assertFails(
    aliceDb.collection("forum_posts").doc("post_2").set({
      authorUid: ALICE_UID,
      authorName: "Anonymous",
      body: "Trying to bypass moderation",
      status: "approved",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot spoof another UID
  await assertFails(
    aliceDb.collection("forum_posts").doc("post_3").set({
      authorUid: BOB_UID,
      authorName: "Bob",
      body: "Spoofed author",
      status: "pending",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot include @DocumentId `id` field
  await assertFails(
    aliceDb.collection("forum_posts").doc("post_4").set({
      id: "post_4",
      authorUid: ALICE_UID,
      authorName: "Anonymous",
      body: "Extra id field",
      status: "pending",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot supply future timestamp
  await assertFails(
    aliceDb.collection("forum_posts").doc("post_5").set({
      authorUid: ALICE_UID,
      authorName: "Anonymous",
      body: "Future timestamp",
      status: "pending",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});

test("Moderation isolation: pending posts visible only to author or verified admin", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTime(5000);
    await db.collection("forum_posts").doc("pending_alice").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      body: "Waiting review",
      status: "pending",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("forum_posts").doc("approved_bob").set({
      authorUid: BOB_UID,
      authorName: "Bob",
      body: "Visible report",
      status: "approved",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  // Filtered queries match repository
  await assertSucceeds(
    bobDb.collection("forum_posts").where("status", "==", "approved").get()
  );
  await assertFails(bobDb.collection("forum_posts").get());
  await assertFails(bobDb.collection("forum_posts").doc("pending_alice").get());
  await assertSucceeds(
    aliceDb.collection("forum_posts").doc("pending_alice").get()
  );
  await assertSucceeds(
    aliceDb.collection("forum_posts").where("authorUid", "==", ALICE_UID).get()
  );

  // Spoofed unverified admin email cannot moderate
  await assertFails(
    spoofAdminDb.collection("forum_posts").doc("pending_alice").update({
      status: "approved",
      updatedAt: pastTime(500),
    })
  );

  // Non-admin cannot approve
  await assertFails(
    aliceDb.collection("forum_posts").doc("pending_alice").update({
      status: "approved",
      updatedAt: pastTime(500),
    })
  );

  // Verified admin can list pending & approve
  await assertSucceeds(
    adminDb.collection("forum_posts").where("status", "==", "pending").get()
  );
  await assertSucceeds(
    adminDb.collection("forum_posts").doc("pending_alice").update({
      status: "approved",
      updatedAt: pastTime(500),
    })
  );
});

test("Comments and 1-10 ratings enforce auth, parent existence, and batch atomicity", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastTime(5000);
    await db.collection("forum_posts").doc("post_live").set({
      authorUid: ALICE_UID,
      authorName: "Alice",
      body: "Live approved post",
      status: "approved",
      ratingCount: 0,
      ratingSum: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Comment create must be pending
  await assertSucceeds(
    bobDb
      .collection("forum_posts")
      .doc("post_live")
      .collection("comments")
      .doc("c_1")
      .set({
        authorUid: BOB_UID,
        authorName: "Anonymous",
        body: "Confirmed traffic cleared.",
        status: "pending",
        createdAt: pastTime(1000),
        updatedAt: pastTime(1000),
      })
  );

  // Invalid score rejected
  await assertFails(
    bobDb
      .collection("forum_posts")
      .doc("post_live")
      .collection("ratings")
      .doc(BOB_UID)
      .set({
        userId: BOB_UID,
        score: 11,
        updatedAt: pastTime(1000),
      })
  );

  // Cannot update aggregate without rating doc in same batch
  await assertFails(
    bobDb.collection("forum_posts").doc("post_live").update({
      ratingCount: 1,
      ratingSum: 8,
      updatedAt: pastTime(500),
    })
  );

  // Atomic rating batch succeeds
  const batch = bobDb.batch();
  const postRef = bobDb.collection("forum_posts").doc("post_live");
  const ratingRef = postRef.collection("ratings").doc(BOB_UID);
  batch.set(ratingRef, {
    userId: BOB_UID,
    score: 8,
    updatedAt: pastTime(500),
  });
  batch.update(postRef, {
    ratingCount: 1,
    ratingSum: 8,
    updatedAt: pastTime(500),
  });
  await assertSucceeds(batch.commit());

  // Cross-user cannot read or write another user's rating doc
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("forum_posts")
      .doc("post_live")
      .collection("ratings")
      .doc(BOB_UID)
      .get()
  );

  // Admin can update urgency alert config; non-admin cannot
  await assertFails(
    bobDb.collection("forum_meta").doc("config").set({
      activeAlertLevel: 3,
      activeAlertMessage: "Fake alarm",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("forum_meta").doc("config").set({
      activeAlertLevel: 2,
      activeAlertMessage: "Road closure at exit 25",
      passcodeSalt: "abc123",
      passcodeHash: "deadbeef",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(bobDb.collection("forum_meta").doc("config").get());
});
