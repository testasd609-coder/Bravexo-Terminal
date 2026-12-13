const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_uid";
const ADMIN_EMAIL = "testasd609@gmail.com";
const ALICE_UID = "alice_uid_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_uid_456";
const BOB_EMAIL = "bob@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

// 1. Unauthenticated denial across all collections
test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("admins").get());
  await assertFails(db.collection("terminal_accounts").get());
  await assertFails(db.collection("access_requests").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("leaderboard").get());
  await assertFails(
    db.collection("access_requests").doc("req_1").set({
      requesterUid: ALICE_UID,
      requestedUsername: "alice_tr",
      email: ALICE_EMAIL,
      note: "Please approve",
      status: "PENDING",
      deliveryStatus: "CLOUD_SAVED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

// 2. Email Spoofing Test: matching admin email with email_verified=false MUST be rejected
test("Unverified email spoofing admin email is denied admin operations", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("terminal_accounts").doc("brvterminal_admin").set({
      username: "brvterminal_admin",
      usernameLower: "brvterminal_admin",
      email: "kontakt@bravexo.pl",
      emailLower: "kontakt@bravexo.pl",
      role: "ADMIN",
      passwordHash: "AAAAAAAAAAAAAAAAAAAAAA==",
      passwordSalt: "BBBBBBBBBBBB",
      ownerUid: "spoof_uid",
      createdByUid: "spoof_uid",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(spoofDb.collection("access_requests").get());
});

// 3. Bootstrapped Admin (verified owner email) can create/list terminal accounts & admins
test("Verified bootstrapped admin can create terminal accounts and grant admin roles", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate(10000);
  await assertSucceeds(
    adminDb.collection("terminal_accounts").doc("alice_tr").set({
      username: "alice_tr",
      usernameLower: "alice_tr",
      email: ALICE_EMAIL,
      emailLower: ALICE_EMAIL,
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_1234567890",
      passwordSalt: "SALT_BASE64_1234",
      ownerUid: "",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(adminDb.collection("terminal_accounts").get());

  // Shadow update test: injecting ghost field fails
  await assertFails(
    adminDb.collection("terminal_accounts").doc("alice_tr").update({
      ghostField: true,
      updatedAt: pastDate(1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    adminDb.collection("terminal_accounts").doc("future_acc").set({
      username: "future_acc",
      usernameLower: "future_acc",
      email: "future@example.com",
      emailLower: "future@example.com",
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_1234567890",
      passwordSalt: "SALT_BASE64_1234",
      ownerUid: "",
      createdByUid: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Admin can add another admin grant
  await assertSucceeds(
    adminDb.collection("admins").doc(BOB_UID).set({
      uid: BOB_UID,
      email: BOB_EMAIL,
      username: "bob_admin",
      grantedAt: ts,
    })
  );
});

// 4. Regular user isolation & PII protection on terminal_accounts
test("Regular user can only query their own assigned account and cannot self-escalate", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const rootDb = ctx.firestore();
    await rootDb.collection("terminal_accounts").doc("alice_tr").set({
      username: "alice_tr",
      usernameLower: "alice_tr",
      email: ALICE_EMAIL,
      emailLower: ALICE_EMAIL,
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_1234567890",
      passwordSalt: "SALT_BASE64_1234",
      ownerUid: "",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await rootDb.collection("terminal_accounts").doc("bob_tr").set({
      username: "bob_tr",
      usernameLower: "bob_tr",
      email: BOB_EMAIL,
      emailLower: BOB_EMAIL,
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_0987654321",
      passwordSalt: "SALT_BASE64_5678",
      ownerUid: BOB_UID,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Filtered Kotlin query matching emailLower succeeds
  await assertSucceeds(
    aliceDb
      .collection("terminal_accounts")
      .where("emailLower", "==", ALICE_EMAIL)
      .get()
  );

  // Unfiltered list fails (PII Blanket & Query Trust guard)
  await assertFails(aliceDb.collection("terminal_accounts").get());

  // Reading Bob's account fails
  await assertFails(aliceDb.collection("terminal_accounts").doc("bob_tr").get());

  // Regular user cannot create an admin or terminal account
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: ALICE_EMAIL,
      username: "alice_tr",
      grantedAt: pastDate(),
    })
  );

  // Regular user can bind their own ownerUid once on login
  await assertSucceeds(
    aliceDb.collection("terminal_accounts").doc("alice_tr").update({
      ownerUid: ALICE_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Regular user CANNOT escalate role to ADMIN
  await assertFails(
    aliceDb.collection("terminal_accounts").doc("alice_tr").update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );
});

// 5. Access requests: user can submit PENDING request & see own requests; only admin approves
test("Access requests enforce ownership, PENDING state, and admin-only approval", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate(5000);
  // Alice creates a valid PENDING access request
  await assertSucceeds(
    aliceDb.collection("access_requests").doc("req_alice_1").set({
      requesterUid: ALICE_UID,
      requestedUsername: "alice_trader",
      email: ALICE_EMAIL,
      note: "Chce dolaczyc do Bravexo",
      status: "PENDING",
      deliveryStatus: "Zapisano globalnie w chmurze Bravexo",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot submit an already-APPROVED request
  await assertFails(
    aliceDb.collection("access_requests").doc("req_alice_cheat").set({
      requesterUid: ALICE_UID,
      requestedUsername: "alice_cheat",
      email: ALICE_EMAIL,
      note: "",
      status: "APPROVED",
      deliveryStatus: "CLOUD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can query her own requests; Bob cannot read Alice's request
  await assertSucceeds(
    aliceDb
      .collection("access_requests")
      .where("requesterUid", "==", ALICE_UID)
      .get()
  );
  await assertFails(bobDb.collection("access_requests").doc("req_alice_1").get());
  await assertFails(bobDb.collection("access_requests").get());

  // Alice cannot self-approve
  await assertFails(
    aliceDb.collection("access_requests").doc("req_alice_1").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list all requests and approve Alice's request
  await assertSucceeds(adminDb.collection("access_requests").get());
  await assertSucceeds(
    adminDb.collection("access_requests").doc("req_alice_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );
});

// 6. User profile cloud sync isolation
test("User profile sync enforces strict per-user ownership and immutable createdAt", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate(8000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Trader",
      handle: "@alice",
      bio: "Solana memecoin trader",
      displayCurrency: "USD",
      solBalance: 12.5,
      usdcBalance: 400.0,
      xp: 350,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update preserves createdAt and allows valid lastHandleChangeMillis
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayCurrency: "SOL",
      solBalance: 15.0,
      lastHandleChangeMillis: Date.now(),
      updatedAt: pastDate(1000),
    })
  );

  // Negative lastHandleChangeMillis is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastHandleChangeMillis: -5,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      solBalance: 999999.0,
      updatedAt: pastDate(500),
    })
  );
});

// 7. Global earnings leaderboard: signed-in read, strict owner/admin write, bounds & no forging
test("Global leaderboard allows signed-in reads and owner-only validated writes", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate(3000);
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_tr",
      displayName: "Alice Sniper",
      handle: "@alice",
      realizedPnlSol: 4.25,
      totalPnlSol: 5.1,
      totalPnlUsd: 918.0,
      winRatePercent: 75.0,
      closedTrades: 8,
      totalPortfolioSol: 15.1,
      updatedAt: ts,
    })
  );

  // Signed-in Bob can read the full global leaderboard
  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertSucceeds(bobDb.collection("leaderboard").doc(ALICE_UID).get());

  // Bob CANNOT overwrite or delete Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      totalPnlUsd: -9999.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).delete());

  // Out-of-bounds winRatePercent (> 100) or extra PII field rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_tr",
      displayName: "Bob",
      handle: "@bob",
      realizedPnlSol: 1.0,
      totalPnlSol: 1.0,
      totalPnlUsd: 180.0,
      winRatePercent: 150.0,
      closedTrades: 2,
      totalPortfolioSol: 11.0,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_tr",
      displayName: "Bob",
      handle: "@bob",
      email: BOB_EMAIL,
      realizedPnlSol: 1.0,
      totalPnlSol: 1.0,
      totalPnlUsd: 180.0,
      winRatePercent: 50.0,
      closedTrades: 2,
      totalPortfolioSol: 11.0,
      updatedAt: ts,
    })
  );

  // Admin can delete a removed user's leaderboard entry
  await assertSucceeds(adminDb.collection("leaderboard").doc(ALICE_UID).delete());
});

// 8. Admin Panel controls: reject/delete access requests & delete global accounts
test("Admin can reject/delete access requests and delete global accounts; regular users denied", async () => {
  const ts = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const rootDb = ctx.firestore();
    await rootDb.collection("access_requests").doc("req_reject_1").set({
      requesterUid: BOB_UID,
      requestedUsername: "bob_new",
      email: BOB_EMAIL,
      note: "Daj dostep",
      status: "PENDING",
      deliveryStatus: "CLOUD",
      createdAt: ts,
      updatedAt: ts,
    });
    await rootDb.collection("terminal_accounts").doc("bob_old").set({
      username: "bob_old",
      usernameLower: "bob_old",
      email: BOB_EMAIL,
      emailLower: BOB_EMAIL,
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_0987654321",
      passwordSalt: "SALT_BASE64_5678",
      ownerUid: BOB_UID,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Non-admin cannot reject or delete requests or accounts
  await assertFails(
    aliceDb.collection("access_requests").doc("req_reject_1").update({
      status: "REJECTED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("access_requests").doc("req_reject_1").delete());
  await assertFails(aliceDb.collection("terminal_accounts").doc("bob_old").delete());

  // Admin can reject request, delete request, and delete terminal account
  await assertSucceeds(
    adminDb.collection("access_requests").doc("req_reject_1").update({
      status: "REJECTED",
      deliveryStatus: "Odrzucony przez Administratora",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(adminDb.collection("access_requests").doc("req_reject_1").delete());
  await assertSucceeds(adminDb.collection("terminal_accounts").doc("bob_old").delete());
});

// 9. Legal consent persistence and validation on /users/{uid}
test("User can save valid legalConsent in /users/{uid}; invalid consent or cross-user tampering fails", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate(5000);
  // Alice creates her profile with valid legalConsent
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Trader",
      handle: "@alice",
      bio: "",
      displayCurrency: "SOL",
      solBalance: 10.0,
      usdcBalance: 0.0,
      xp: 0,
      legalConsent: {
        accepted: true,
        version: "1.0",
        acceptedAt: ts,
      },
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice updates legalConsent to a newer version cleanly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      legalConsent: {
        accepted: true,
        version: "1.1",
        acceptedAt: pastDate(1000),
      },
      updatedAt: pastDate(1000),
    })
  );

  // Future acceptedAt or extra field inside legalConsent is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      legalConsent: {
        accepted: true,
        version: "1.0",
        acceptedAt: new Date(Date.now() + 60000),
      },
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      legalConsent: {
        accepted: true,
        version: "1.0",
        acceptedAt: pastDate(500),
        extra: "forbidden",
      },
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot modify Alice's legalConsent
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      legalConsent: {
        accepted: false,
        version: "1.0",
        acceptedAt: pastDate(500),
      },
      updatedAt: pastDate(500),
    })
  );
});

// 10. Self-service account deletion: user can delete own profile, subcollections, leaderboard, requests, and non-admin account
test("User can delete all own cloud records on account deletion, but never another user's or admin accounts", async () => {
  const ts = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const rootDb = ctx.firestore();
    await rootDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice",
      bio: "",
      displayCurrency: "SOL",
      solBalance: 10.0,
      usdcBalance: 0.0,
      xp: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await rootDb.collection("users").doc(ALICE_UID).collection("trades").doc("t1").set({
      mint: "mint1",
      side: "BUY",
    });
    await rootDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_tr",
      displayName: "Alice",
      handle: "@alice",
      realizedPnlSol: 1.0,
      totalPnlSol: 1.0,
      totalPnlUsd: 180.0,
      winRatePercent: 100.0,
      closedTrades: 1,
      totalPortfolioSol: 11.0,
      updatedAt: ts,
    });
    await rootDb.collection("access_requests").doc("req_alice_del").set({
      requesterUid: ALICE_UID,
      requestedUsername: "alice_tr",
      email: ALICE_EMAIL,
      note: "",
      status: "APPROVED",
      deliveryStatus: "CLOUD",
      createdAt: ts,
      updatedAt: ts,
    });
    await rootDb.collection("terminal_accounts").doc("alice_acc_del").set({
      username: "alice_tr",
      usernameLower: "alice_tr",
      email: ALICE_EMAIL,
      emailLower: ALICE_EMAIL,
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_1234567890",
      passwordSalt: "SALT_BASE64_1234",
      ownerUid: ALICE_UID,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await rootDb.collection("terminal_accounts").doc("bob_acc_keep").set({
      username: "bob_tr",
      usernameLower: "bob_tr",
      email: BOB_EMAIL,
      emailLower: BOB_EMAIL,
      role: "USER",
      passwordHash: "HASH_BASE64_SAMPLE_0987654321",
      passwordSalt: "SALT_BASE64_5678",
      ownerUid: BOB_UID,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ALICE_EMAIL,
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: BOB_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Bob cannot delete Alice's subcollection, profile, request, or account
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trades").doc("t1").delete());
  await assertFails(bobDb.collection("access_requests").doc("req_alice_del").delete());
  await assertFails(bobDb.collection("terminal_accounts").doc("alice_acc_del").delete());

  // Alice cannot delete Bob's account
  await assertFails(aliceDb.collection("terminal_accounts").doc("bob_acc_keep").delete());

  // Alice CAN delete all of her own cloud records
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("trades").doc("t1").delete());
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("access_requests").doc("req_alice_del").delete());
  await assertSucceeds(aliceDb.collection("terminal_accounts").doc("alice_acc_del").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

