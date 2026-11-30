const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dev_123";
const BOB_UID = "bob_user_456";
const ADMIN_UID = "admin_aayush_001";
const ADMIN_EMAIL = "neniwalayush93@gmail.com";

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

test("Unauthenticated users are denied reads and writes on all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("apps").where("status", "==", "approved").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("developers").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("reports").get());
});

test("User profile isolation and privilege escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_dev",
      displayName: "Alice",
      email: "alice@example.com",
      photoUrl: "",
      role: "user",
      bio: "",
      languagePref: "hi",
      themePref: "dark",
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create with suspended=true or admin role
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_evil",
      displayName: "Bob",
      role: "admin",
      languagePref: "hi",
      themePref: "dark",
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // User cannot grant themselves admin
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      adminUid: ALICE_UID,
      email: "alice@example.com",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );
});

test("Developer registration and pending-only app submission", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("developers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studioName: "Alice Apps",
      tagline: "Clean tools",
      description: "Building independent Android apps.",
      websiteUrl: "https://example.com",
      contactEmail: "alice@example.com",
      verifiedBadge: false,
      appCount: 0,
      totalDownloads: 0,
      suspended: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-verify developer badge
  await assertFails(
    aliceDb.collection("developers").doc(ALICE_UID).update({
      verifiedBadge: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot submit app directly as approved
  await assertFails(
    aliceDb.collection("apps").doc("app_1").set({
      developerId: ALICE_UID,
      developerName: "Alice Apps",
      developerVerified: false,
      name: "Bypass App",
      shortDescription: "Attempting to bypass review",
      description: "Long description exceeding twenty characters for validation.",
      category: "Tools",
      iconUrl: "",
      screenshotUrls: [],
      versionName: "1.0.0",
      versionCode: 1,
      apkSizeMb: 10.0,
      minAndroidVersion: "Android 8.0+",
      changelog: "Initial",
      downloadUrl: "https://example.com/app.apk",
      privacyPolicyUrl: "",
      permissionsDisclosure: ["Internet"],
      supportContact: "alice@example.com",
      status: "approved",
      featured: false,
      trending: false,
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid pending submission succeeds
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_1").set({
      developerId: ALICE_UID,
      developerName: "Alice Apps",
      developerVerified: false,
      name: "Utility Master",
      shortDescription: "Helpful daily Android utility",
      description: "A clean independent utility application built for Android users.",
      category: "Tools",
      iconUrl: "",
      screenshotUrls: [],
      versionName: "1.0.0",
      versionCode: 1,
      apkSizeMb: 12.5,
      minAndroidVersion: "Android 8.0+",
      changelog: "Initial release",
      downloadUrl: "https://example.com/utility.apk",
      privacyPolicyUrl: "https://example.com/privacy",
      permissionsDisclosure: ["Internet"],
      supportContact: "alice@example.com",
      status: "pending",
      featured: false,
      trending: false,
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin email spoofing rejected, verified bootstrap admin can approve, and reviews/downloads work", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("apps").doc("app_1").set({
      developerId: ALICE_UID,
      developerName: "Alice Apps",
      developerVerified: false,
      name: "Utility Master",
      shortDescription: "Helpful daily Android utility",
      description: "A clean independent utility application built for Android users.",
      category: "Tools",
      iconUrl: "",
      screenshotUrls: [],
      versionName: "1.0.0",
      versionCode: 1,
      apkSizeMb: 12.5,
      minAndroidVersion: "Android 8.0+",
      changelog: "Initial release",
      downloadUrl: "https://example.com/utility.apk",
      privacyPolicyUrl: "",
      permissionsDisclosure: ["Internet"],
      supportContact: "alice@example.com",
      status: "pending",
      featured: false,
      trending: false,
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unverified email spoof must fail
  await assertFails(
    spoofAdminDb.collection("apps").doc("app_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin approves app
  await assertSucceeds(
    realAdminDb.collection("apps").doc("app_1").update({
      status: "approved",
      rejectionReason: "Approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Public filtered query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(bobDb.collection("apps").where("status", "==", "approved").get());
  await assertFails(bobDb.collection("apps").get());

  // Bob submits 1 review keyed by BOB_UID
  await assertSucceeds(
    bobDb.collection("apps").doc("app_1").collection("reviews").doc(BOB_UID).set({
      appId: "app_1",
      userId: BOB_UID,
      username: "Bob",
      userPhotoUrl: "",
      rating: 5,
      comment: "Great lightweight utility!",
      reportedCount: 0,
      hidden: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot inflate downloadCount by +50
  await assertFails(
    bobDb.collection("apps").doc("app_1").update({ downloadCount: 50 })
  );

  // Bob can increment downloadCount by +1
  await assertSucceeds(
    bobDb.collection("apps").doc("app_1").update({ downloadCount: 1 })
  );
});
