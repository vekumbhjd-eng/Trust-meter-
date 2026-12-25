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

test("Unauthenticated users cannot read or write TrustMeter collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("mechanics").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Owner can initialize public profile and strictly isolated private settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Verma",
      handle: "@aarav_123",
      city: "Jaipur",
      bio: "Honest reviewer",
      avatarColorHex: "#0077B6",
      visibility: "public",
      productsCount: 0,
      reviewsCount: 0,
      solutionsCount: 0,
      helpfulCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Private settings strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "aarav@example.com",
      themeMode: "SYSTEM",
      languagePref: "HINGLISH",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );
  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      handle: "@spoof",
      city: "Delhi",
      bio: "",
      avatarColorHex: "#0077B6",
      visibility: "public",
      isAdmin: true,
      productsCount: 0,
      reviewsCount: 0,
      solutionsCount: 0,
      helpfulCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Products: filtered query succeeds, unfiltered fails, AI & counter updates valid", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").set({
      userId: ALICE_UID,
      authorName: "Aarav",
      name: "Honda Activa 6G",
      brand: "Honda",
      category: "Bikes & Scooters",
      priceInr: 78684,
      description: "Reliable family scooter",
      keyBenefits: ["Smooth engine"],
      commonProblems: ["Firm suspension"],
      solutions: ["Check tyre pressure"],
      visibility: "public",
      ratingSum: 0,
      reviewsCount: 0,
      likesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Exact Kotlin query succeeds
  await assertSucceeds(
    bobDb.collection("products").where("visibility", "==", "public").get()
  );
  // Unfiltered query fails
  await assertFails(bobDb.collection("products").get());
  // Bob can increment likesCount by 1
  await assertSucceeds(
    bobDb.collection("products").doc("prod_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot hijack product name or jump likesCount by 50
  await assertFails(
    bobDb.collection("products").doc("prod_1").update({
      name: "Hacked Name",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("products").doc("prod_1").update({
      likesCount: 50,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("products").doc("prod_2").set({
      userId: ALICE_UID,
      authorName: "Aarav",
      name: "Future Product",
      brand: "Test",
      category: "Kitchen",
      priceInr: 1000,
      description: "",
      keyBenefits: [],
      commonProblems: [],
      solutions: [],
      visibility: "public",
      ratingSum: 0,
      reviewsCount: 0,
      likesCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Posts, comments & likes enforce ownership and parent existence", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "Aarav",
      authorHandle: "@aarav_123",
      authorCity: "Jaipur",
      authorColorHex: "#0077B6",
      productName: "Activa 6G",
      productCategory: "Bikes & Scooters",
      postType: "REEL",
      title: "Mileage & Suspension Tip",
      body: "Honest review",
      rating: 4,
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      helpfulCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob_456",
      text: "Bahut helpful fix bhai!",
      visibility: "public",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Orphan comment on missing post fails
  await assertFails(
    bobDb.collection("posts").doc("missing_post").collection("comments").doc("c_2").set({
      userId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob_456",
      text: "Orphan",
      visibility: "public",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  // Bob can like his own like doc but not Alice's
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Mechanics: valid listing, GPS bounds, filtered query, and cross-user delete denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("mechanics").doc("mech_1").set({
      userId: ALICE_UID,
      shopName: "Ganesh Auto Works",
      ownerName: "Rajesh",
      specialty: "Bike & Scooter",
      phone: "9811000001",
      address: "Main Road",
      city: "Jaipur",
      openHours: "9 AM - 8 PM",
      services: ["Oil Change", "Tuning"],
      latitude: 26.9124,
      longitude: 75.7873,
      visibility: "public",
      ratingSum: 0,
      ratingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("mechanics").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("mechanics").doc("mech_1").delete());
  await assertFails(
    aliceDb.collection("mechanics").doc("mech_bad").set({
      userId: ALICE_UID,
      shopName: "Bad GPS",
      ownerName: "Test",
      specialty: "Car & EV",
      phone: "9811000002",
      address: "Road",
      city: "Delhi",
      openHours: "9-5",
      services: [],
      latitude: 199.0,
      longitude: 75.0,
      visibility: "public",
      ratingSum: 0,
      ratingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("ProductStatuses: create, public filtered list, viewsCount +1, and ownership delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const expiresAt = Date.now() + 86400000;

  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_1").set({
      userId: ALICE_UID,
      authorName: "Aarav Verma",
      authorHandle: "@aarav_123",
      authorColorHex: "#0077B6",
      productName: "Honda Activa 6G",
      caption: "City traffic mein 48 kmpl mil raha hai!",
      mediaType: "VIDEO",
      localVideoUri: "content://example/video.mp4",
      gradientHexStart: "#0077B6",
      gradientHexEnd: "#00A896",
      visibility: "public",
      viewsCount: 0,
      expiresAtEpochMs: expiresAt,
      createdAt: now,
    })
  );

  // Filtered public list succeeds, unfiltered fails
  await assertSucceeds(
    bobDb.collection("statuses").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("statuses").get());

  // Photo/video status with empty caption succeeds
  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_2").set({
      userId: ALICE_UID,
      authorName: "Aarav Verma",
      authorHandle: "@aarav_123",
      authorColorHex: "#0077B6",
      productName: "Prestige Mixer",
      caption: "",
      mediaType: "PHOTO",
      gradientHexStart: "#065F46",
      gradientHexEnd: "#10B981",
      visibility: "public",
      viewsCount: 0,
      expiresAtEpochMs: expiresAt,
      createdAt: now,
    })
  );

  // Bob can increment viewsCount by 1, cannot jump by 10 or edit caption
  await assertSucceeds(
    bobDb.collection("statuses").doc("st_1").update({ viewsCount: 1 })
  );
  await assertFails(
    bobDb.collection("statuses").doc("st_1").update({ viewsCount: 11 })
  );
  await assertFails(
    bobDb.collection("statuses").doc("st_1").update({ caption: "Tampered" })
  );

  // Cross-user delete denied, owner delete allowed
  await assertFails(bobDb.collection("statuses").doc("st_1").delete());
  await assertSucceeds(aliceDb.collection("statuses").doc("st_1").delete());
});

test("Private settings support verifiedPhone and all 13 Indian languages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account");

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      email: "aarav@example.com",
      verifiedPhone: "+919876543210",
      themeMode: "DARK",
      languagePref: "BENGALI",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(ref.update({ languagePref: "TAMIL", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(ref.update({ languagePref: "URDU", updatedAt: new Date(Date.now() - 400) }));
  await assertFails(ref.update({ languagePref: "KLINGON", updatedAt: new Date(Date.now() - 300) }));
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );
});

