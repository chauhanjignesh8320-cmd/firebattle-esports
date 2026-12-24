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
const ADMIN_UID = "admin_owner_001";
const ADMIN_EMAIL = "chauhanjignesh8320@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("attacker_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function pastDate(msAgo = 5000) {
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

test("Unauthenticated user is denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("matches").where("status", "==", "LIVE").get());
  await assertFails(unauth.collection("settings").doc("app").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "a@b.com",
      ign: "AliceFF",
      gameUid: "123456",
      phone: "9876543210",
      wallet: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Spoofed admin with unverified email is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("settings").doc("app").set({
      upiId: "hack@upi",
      upiName: "Hacker",
      adminPhone: "9999999999",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    spoofDb.collection("matches").doc("match_1").set({
      title: "Fake Match",
      game: "Free Fire MAX",
      matchTime: "8:30 PM",
      mapName: "Bermuda",
      entry: 20,
      perKill: 10,
      prize: 500,
      slots: 48,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: "attacker_999",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Player profile creation, isolation, and wallet protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  // Cannot create profile with non-zero wallet
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 500,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Valid create with wallet == 0
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Valid profile update without changing wallet
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "AlicePro",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot inflate own wallet
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wallet: 1000,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot read Alice's PII or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Admin manages settings, matches, deposits, withdrawals, and user wallets", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  // Admin writes settings/app
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      updatedAt: pastDate(),
    })
  );

  // Signed-in player can get settings/app, cannot list settings or write settings
  await assertSucceeds(aliceDb.collection("settings").doc("app").get());
  await assertFails(aliceDb.collection("settings").get());
  await assertFails(
    aliceDb.collection("settings").doc("app").update({
      upiId: "evil@upi",
      updatedAt: pastDate(1000),
    })
  );

  // Admin creates LIVE match
  await assertSucceeds(
    adminDb.collection("matches").doc("match_1").set({
      title: "Solo Bermuda #1",
      game: "Free Fire MAX",
      matchTime: "Today 8:30 PM",
      mapName: "Bermuda",
      entry: 50,
      perKill: 25,
      prize: 1000,
      slots: 48,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Player query aligned with rules (.where status == LIVE) succeeds; unfiltered list fails
  await assertSucceeds(aliceDb.collection("matches").where("status", "==", "LIVE").get());
  await assertFails(aliceDb.collection("matches").get());

  // Admin updates Room ID & Password
  await assertSucceeds(
    adminDb.collection("matches").doc("match_1").update({
      roomId: "884422",
      roomPass: "FIRE99",
      updatedAt: pastDate(1000),
    })
  );
});

test("Atomic join match deducts wallet, increments joinedCount, and prevents free joins", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 100,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("matches").doc("match_1").set({
      title: "Solo Bermuda #1",
      game: "Free Fire MAX",
      matchTime: "Today 8:30 PM",
      mapName: "Bermuda",
      entry: 40,
      perKill: 20,
      prize: 800,
      slots: 48,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Fail if trying to create registration without deducting wallet & incrementing joinedCount
  await assertFails(
    aliceDb.collection("registrations").doc(`match_1_${ALICE_UID}`).set({
      matchId: "match_1",
      userId: ALICE_UID,
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      entryPaid: 40,
      createdAt: pastDate(1000),
    })
  );

  // Atomic batch join succeeds
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("registrations").doc(`match_1_${ALICE_UID}`), {
    matchId: "match_1",
    userId: ALICE_UID,
    ign: "AliceFF",
    gameUid: "99887766",
    phone: "9876543210",
    entryPaid: 40,
    createdAt: pastDate(1000),
  });
  batch.update(aliceDb.collection("matches").doc("match_1"), {
    joinedCount: 1,
    updatedAt: pastDate(1000),
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 60,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Duplicate join fails
  const dupBatch = aliceDb.batch();
  dupBatch.set(aliceDb.collection("registrations").doc(`match_1_${ALICE_UID}`), {
    matchId: "match_1",
    userId: ALICE_UID,
    ign: "AliceFF",
    gameUid: "99887766",
    phone: "9876543210",
    entryPaid: 40,
    createdAt: pastDate(500),
  });
  dupBatch.update(aliceDb.collection("matches").doc("match_1"), {
    joinedCount: 2,
    updatedAt: pastDate(500),
  });
  dupBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 20,
    updatedAt: pastDate(500),
  });
  await assertFails(dupBatch.commit());

  // Scoped registration query succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("registrations").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("registrations").get());
  await assertSucceeds(adminDb.collection("registrations").get());
});

test("Deposit & Withdrawal workflow with atomic wallet balance guards", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 100,
      winningBalance: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Player submits deposit request (cannot self-approve)
  await assertFails(
    aliceDb.collection("deposits").doc("dep_bad").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 200,
      utr: "123456789012",
      status: "Approved",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_1").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 200,
      utr: "123456789012",
      status: "Pending",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Scoped query works, unfiltered fails for player
  await assertSucceeds(aliceDb.collection("deposits").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("deposits").get());

  // Admin approves deposit atomically (wallet 100 -> 300, winningBalance stays 0)
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("deposits").doc("dep_1"), {
    status: "Approved",
    updatedAt: pastDate(500),
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    wallet: 300,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(approveBatch.commit());

  // Player CANNOT withdraw freshly deposited money without Winning balance!
  const instantDepositWdBatch = aliceDb.batch();
  instantDepositWdBatch.set(aliceDb.collection("withdrawals").doc("wd_deposit_blocked"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 150,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(450),
    updatedAt: pastDate(450),
  });
  instantDepositWdBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 150,
    updatedAt: pastDate(450),
  });
  await assertFails(instantDepositWdBatch.commit());

  // Player wins a match prize (admin credits ₹200 winningBalance -> wallet 500, winningBalance 200)
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      wallet: 500,
      winningBalance: 200,
      updatedAt: pastDate(420),
    })
  );

  // Withdrawal without deducting wallet/winningBalance fails
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_bad").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 150,
      upiId: "alice@ybl",
      status: "Pending",
      createdAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  // Player CANNOT inflate own winningBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      winningBalance: 400,
      updatedAt: pastDate(350),
    })
  );

  // Atomic withdrawal request deducts BOTH wallet (500 -> 350) and winningBalance (200 -> 50)
  const wdBatch = aliceDb.batch();
  wdBatch.set(aliceDb.collection("withdrawals").doc("wd_1"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 150,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(300),
    updatedAt: pastDate(300),
  });
  wdBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 350,
    winningBalance: 50,
    updatedAt: pastDate(300),
  });
  await assertSucceeds(wdBatch.commit());

  // Admin rejects and refunds withdrawal (wallet 350 -> 500, winningBalance 50 -> 200)
  const rejectBatch = adminDb.batch();
  rejectBatch.update(adminDb.collection("withdrawals").doc("wd_1"), {
    status: "Rejected",
    updatedAt: pastDate(100),
  });
  rejectBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    wallet: 500,
    winningBalance: 200,
    updatedAt: pastDate(100),
  });
  await assertSucceeds(rejectBatch.commit());
});

test("Refer & Earn enforces unique code claim, single redemption, non-self referral, and exact bonus math", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789", { email: "c@test.com", email_verified: true }).firestore();

  // Admin sets referralBonus = 25 and valid appDownloadUrl
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      referralBonus: 25,
      appDownloadUrl: "https://github.com/chauhanjignesh8320-cmd/firebattle-esports/releases/latest/download/Firebattle.apk",
      updatedAt: pastDate(10000),
    })
  );

  // Invalid appDownloadUrl scheme is rejected
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      appDownloadUrl: "javascript:alert(1)",
      updatedAt: pastDate(9000),
    })
  );

  // Alice creates profile + referralCode atomically
  const aliceBatch = aliceDb.batch();
  aliceBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    email: "alice@test.com",
    ign: "AliceFF",
    gameUid: "99887766",
    phone: "9876543210",
    wallet: 0,
    referralCode: "FBALICE1",
    referredByUid: "",
    referredByCode: "",
    referralCount: 0,
    referralEarnings: 0,
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
  });
  aliceBatch.set(aliceDb.collection("referralCodes").doc("FBALICE1"), {
    code: "FBALICE1",
    userId: ALICE_UID,
    ign: "AliceFF",
    createdAt: pastDate(5000),
  });
  await assertSucceeds(aliceBatch.commit());

  // Bob had an existing legacy profile without referralCode -> can claim referralCode once
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      ign: "BobBGMI",
      gameUid: "11223344",
      phone: "9876543211",
      wallet: 10,
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    });
  });

  const bobCodeBatch = bobDb.batch();
  bobCodeBatch.set(bobDb.collection("referralCodes").doc("FBBOB456"), {
    code: "FBBOB456",
    userId: BOB_UID,
    ign: "BobBGMI",
    createdAt: pastDate(4000),
  });
  bobCodeBatch.update(bobDb.collection("users").doc(BOB_UID), {
    referralCode: "FBBOB456",
    updatedAt: pastDate(4000),
  });
  await assertSucceeds(bobCodeBatch.commit());

  // Cannot enumerate referralCodes or referrals unfiltered
  await assertFails(bobDb.collection("referralCodes").get());
  await assertFails(bobDb.collection("referrals").get());

  // Lookup specific referralCode succeeds
  await assertSucceeds(bobDb.collection("referralCodes").doc("FBALICE1").get());

  // Self-referral fails
  const selfBatch = aliceDb.batch();
  selfBatch.set(aliceDb.collection("referrals").doc(ALICE_UID), {
    referredUid: ALICE_UID,
    referredIgn: "AliceFF",
    referrerUid: ALICE_UID,
    referrerCode: "FBALICE1",
    bonusAmount: 25,
    createdAt: pastDate(3000),
  });
  selfBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 25,
    referredByUid: ALICE_UID,
    referredByCode: "FBALICE1",
    updatedAt: pastDate(3000),
  });
  await assertFails(selfBatch.commit());

  // Inflated bonus (100 instead of 25) fails
  const cheatBatch = bobDb.batch();
  cheatBatch.set(bobDb.collection("referrals").doc(BOB_UID), {
    referredUid: BOB_UID,
    referredIgn: "BobBGMI",
    referrerUid: ALICE_UID,
    referrerCode: "FBALICE1",
    bonusAmount: 100,
    createdAt: pastDate(2500),
  });
  cheatBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    wallet: 100,
    referralCount: 1,
    referralEarnings: 100,
    updatedAt: pastDate(2500),
  });
  cheatBatch.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 110,
    referredByUid: ALICE_UID,
    referredByCode: "FBALICE1",
    updatedAt: pastDate(2500),
  });
  await assertFails(cheatBatch.commit());

  // Valid atomic referral claim succeeds (Alice 0 -> 25, Bob 10 -> 35)
  const validBatch = bobDb.batch();
  validBatch.set(bobDb.collection("referrals").doc(BOB_UID), {
    referredUid: BOB_UID,
    referredIgn: "BobBGMI",
    referrerUid: ALICE_UID,
    referrerCode: "FBALICE1",
    bonusAmount: 25,
    createdAt: pastDate(2000),
  });
  validBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    wallet: 25,
    referralCount: 1,
    referralEarnings: 25,
    updatedAt: pastDate(2000),
  });
  validBatch.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 35,
    referredByUid: ALICE_UID,
    referredByCode: "FBALICE1",
    updatedAt: pastDate(2000),
  });
  await assertSucceeds(validBatch.commit());

  // Duplicate referral claim by Bob fails
  const dupBatch = bobDb.batch();
  dupBatch.set(bobDb.collection("referrals").doc(BOB_UID), {
    referredUid: BOB_UID,
    referredIgn: "BobBGMI",
    referrerUid: ALICE_UID,
    referrerCode: "FBALICE1",
    bonusAmount: 25,
    createdAt: pastDate(1000),
  });
  dupBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    wallet: 50,
    referralCount: 2,
    referralEarnings: 50,
    updatedAt: pastDate(1000),
  });
  dupBatch.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 60,
    referredByUid: ALICE_UID,
    referredByCode: "FBALICE1",
    updatedAt: pastDate(1000),
  });
  await assertFails(dupBatch.commit());

  // Alice can query referrals where referrerUid == ALICE_UID; Charlie cannot
  await assertSucceeds(aliceDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
  await assertFails(charlieDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
});

test("Organizer withdrawal fee %, minWithdrawal, and sponsor URL rules are enforced", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 300,
      winningBalance: 300,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Reject fee > 20% or unsafe sponsorUrl
  await assertFails(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      withdrawalFeePercent: 25,
      minWithdrawal: 50,
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      withdrawalFeePercent: 10,
      minWithdrawal: 50,
      sponsorUrl: "javascript:alert(1)",
      updatedAt: pastDate(5000),
    })
  );

  // Admin configures 10% withdrawal fee, min ₹50, and sponsor banner
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      withdrawalFeePercent: 10,
      minWithdrawal: 50,
      sponsorTitle: "VIP Diamond Store",
      sponsorSubtitle: "10% Extra Diamonds for Firebattle Players",
      sponsorUrl: "https://example.com/shop",
      updatedAt: pastDate(4000),
    })
  );

  // Withdrawal below minWithdrawal (₹40 < ₹50) fails
  const lowBatch = aliceDb.batch();
  lowBatch.set(aliceDb.collection("withdrawals").doc("wd_low"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 40,
    feeAmount: 4,
    netPayout: 36,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(3000),
    updatedAt: pastDate(3000),
  });
  lowBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 260,
    winningBalance: 260,
    updatedAt: pastDate(3000),
  });
  await assertFails(lowBatch.commit());

  // Withdrawal skipping platform fee (feeAmount=0 instead of 10 on ₹100) fails
  const cheatBatch = aliceDb.batch();
  cheatBatch.set(aliceDb.collection("withdrawals").doc("wd_cheat"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 100,
    feeAmount: 0,
    netPayout: 100,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  });
  cheatBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 200,
    winningBalance: 200,
    updatedAt: pastDate(2000),
  });
  await assertFails(cheatBatch.commit());

  // Valid withdrawal of ₹100 with ₹10 fee and ₹90 netPayout succeeds
  const okBatch = aliceDb.batch();
  okBatch.set(aliceDb.collection("withdrawals").doc("wd_ok"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 100,
    feeAmount: 10,
    netPayout: 90,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  okBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 200,
    winningBalance: 200,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(okBatch.commit());
});

test("Admin profit withdrawal ledger (ownerPayouts) is admin-only and immutable", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  // Player cannot create or list ownerPayouts
  await assertFails(
    aliceDb.collection("ownerPayouts").doc("payout_bad").set({
      adminUid: ALICE_UID,
      amount: 500,
      upiId: "alice@ybl",
      note: "Hack",
      createdAt: pastDate(3000),
    })
  );
  await assertFails(aliceDb.collection("ownerPayouts").get());

  // Admin cannot create with invalid UPI ID
  await assertFails(
    adminDb.collection("ownerPayouts").doc("payout_bad_upi").set({
      adminUid: ADMIN_UID,
      amount: 500,
      upiId: "invalid-upi",
      note: "Profit",
      createdAt: pastDate(2500),
    })
  );

  // Admin creates valid profit withdrawal
  await assertSucceeds(
    adminDb.collection("ownerPayouts").doc("payout_1").set({
      adminUid: ADMIN_UID,
      amount: 500,
      upiId: "owner@okaxis",
      note: "Weekly tournament profit",
      createdAt: pastDate(2000),
    })
  );

  // Admin can list & read, but cannot update or delete (immutable ledger)
  await assertSucceeds(adminDb.collection("ownerPayouts").get());
  await assertFails(aliceDb.collection("ownerPayouts").doc("payout_1").get());
  await assertFails(adminDb.collection("ownerPayouts").doc("payout_1").update({ amount: 999 }));
  await assertFails(adminDb.collection("ownerPayouts").doc("payout_1").delete());
});

test("Match modes (Lone Wolf, Clash Squad, Custom) and team formats (1vs1, 2vs2, 4vs4) are validated", async () => {
  const adminDb = adminContext().firestore();

  // Valid Lone Wolf 1vs1 (2 slots)
  await assertSucceeds(
    adminDb.collection("matches").doc("lw_1v1").set({
      title: "Lone Wolf King 1v1",
      game: "Free Fire MAX",
      matchMode: "Lone Wolf",
      teamFormat: "1vs1",
      matchTime: "9:00 PM",
      mapName: "Iron Cage",
      entry: 50,
      perKill: 0,
      prize: 80,
      slots: 2,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Valid Clash Squad 4vs4 (8 slots)
  await assertSucceeds(
    adminDb.collection("matches").doc("cs_4v4").set({
      title: "CS Squad Clash",
      game: "Free Fire MAX",
      matchMode: "Clash Squad",
      teamFormat: "4vs4",
      matchTime: "9:30 PM",
      mapName: "Bermuda CS",
      entry: 50,
      perKill: 10,
      prize: 320,
      slots: 8,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Invalid matchMode fails
  await assertFails(
    adminDb.collection("matches").doc("bad_mode").set({
      title: "Invalid Mode",
      game: "Free Fire MAX",
      matchMode: "UnknownMode",
      teamFormat: "2vs2",
      matchTime: "10:00 PM",
      mapName: "Bermuda",
      entry: 20,
      perKill: 5,
      prize: 60,
      slots: 4,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Invalid teamFormat fails
  await assertFails(
    adminDb.collection("matches").doc("bad_format").set({
      title: "Invalid Format",
      game: "Free Fire MAX",
      matchMode: "Custom",
      teamFormat: "10vs10",
      matchTime: "10:00 PM",
      mapName: "Bermuda",
      entry: 20,
      perKill: 5,
      prize: 60,
      slots: 20,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Multiple players from separate devices can create profiles and join Free & Paid Custom matches", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  // Admin publishes a Free Custom 1vs1 (entry = 0) and a Paid Custom 4vs4 (entry = 50)
  await assertSucceeds(
    adminDb.collection("matches").doc("free_custom_1v1").set({
      title: "Free Custom Room #1",
      game: "Free Fire MAX",
      matchMode: "Custom",
      teamFormat: "1vs1",
      matchTime: "Tonight 8:00 PM",
      mapName: "Bermuda",
      entry: 0,
      perKill: 0,
      prize: 0,
      slots: 2,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    adminDb.collection("matches").doc("paid_custom_4v4").set({
      title: "Paid Custom 4v4",
      game: "Free Fire MAX",
      matchMode: "Custom",
      teamFormat: "4vs4",
      matchTime: "Tonight 9:00 PM",
      mapName: "Kalahari",
      entry: 50,
      perKill: 10,
      prize: 320,
      slots: 8,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(9000),
      updatedAt: pastDate(9000),
    })
  );

  // Alice and Bob create fresh profiles on two separate devices
  const aliceCreate = aliceDb.batch();
  aliceCreate.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    email: "alice@test.com",
    ign: "AliceDevice1",
    gameUid: "111222333",
    phone: "9876500001",
    wallet: 0,
    referralCode: "FBALICE9",
    referredByUid: "",
    referredByCode: "",
    referralCount: 0,
    referralEarnings: 0,
    createdAt: pastDate(8000),
    updatedAt: pastDate(8000),
  });
  aliceCreate.set(aliceDb.collection("referralCodes").doc("FBALICE9"), {
    code: "FBALICE9",
    userId: ALICE_UID,
    ign: "AliceDevice1",
    createdAt: pastDate(8000),
  });
  await assertSucceeds(aliceCreate.commit());

  const bobCreate = bobDb.batch();
  bobCreate.set(bobDb.collection("users").doc(BOB_UID), {
    userId: BOB_UID,
    email: "bob@test.com",
    ign: "BobDevice2",
    gameUid: "444555666",
    phone: "9876500002",
    wallet: 0,
    referralCode: "FBBOB999",
    referredByUid: "",
    referredByCode: "",
    referralCount: 0,
    referralEarnings: 0,
    createdAt: pastDate(7000),
    updatedAt: pastDate(7000),
  });
  bobCreate.set(bobDb.collection("referralCodes").doc("FBBOB999"), {
    code: "FBBOB999",
    userId: BOB_UID,
    ign: "BobDevice2",
    createdAt: pastDate(7000),
  });
  await assertSucceeds(bobCreate.commit());

  // Both Alice (slot 1) and Bob (slot 2) join the Free Custom match (entry = 0)
  const aliceFreeJoin = aliceDb.batch();
  aliceFreeJoin.set(aliceDb.collection("registrations").doc(`free_custom_1v1_${ALICE_UID}`), {
    matchId: "free_custom_1v1",
    userId: ALICE_UID,
    ign: "AliceDevice1",
    gameUid: "111222333",
    phone: "9876500001",
    entryPaid: 0,
    createdAt: pastDate(6000),
  });
  aliceFreeJoin.update(aliceDb.collection("matches").doc("free_custom_1v1"), {
    joinedCount: 1,
    updatedAt: pastDate(6000),
  });
  await assertSucceeds(aliceFreeJoin.commit());

  const bobFreeJoin = bobDb.batch();
  bobFreeJoin.set(bobDb.collection("registrations").doc(`free_custom_1v1_${BOB_UID}`), {
    matchId: "free_custom_1v1",
    userId: BOB_UID,
    ign: "BobDevice2",
    gameUid: "444555666",
    phone: "9876500002",
    entryPaid: 0,
    createdAt: pastDate(5000),
  });
  bobFreeJoin.update(bobDb.collection("matches").doc("free_custom_1v1"), {
    joinedCount: 2,
    updatedAt: pastDate(5000),
  });
  await assertSucceeds(bobFreeJoin.commit());

  // Admin credits Bob ₹100; Bob joins Paid Custom match (entry = 50, wallet 100 -> 50)
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      wallet: 100,
      updatedAt: pastDate(4000),
    })
  );
  const bobPaidJoin = bobDb.batch();
  bobPaidJoin.set(bobDb.collection("registrations").doc(`paid_custom_4v4_${BOB_UID}`), {
    matchId: "paid_custom_4v4",
    userId: BOB_UID,
    ign: "BobDevice2",
    gameUid: "444555666",
    phone: "9876500002",
    entryPaid: 50,
    createdAt: pastDate(3000),
  });
  bobPaidJoin.update(bobDb.collection("matches").doc("paid_custom_4v4"), {
    joinedCount: 1,
    updatedAt: pastDate(3000),
  });
  bobPaidJoin.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 50,
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(bobPaidJoin.commit());
});

test("Admin settles match winner & kills atomically, credits player wallet, and blocks player self-award", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceWinner",
      gameUid: "777888999",
      phone: "9876543210",
      wallet: 10,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("matches").doc("lw_final").set({
      title: "Lone Wolf Final",
      game: "Free Fire MAX",
      matchMode: "Lone Wolf",
      teamFormat: "1vs1",
      matchTime: "9:00 PM",
      mapName: "Iron Cage",
      entry: 50,
      perKill: 10,
      prize: 80,
      slots: 2,
      joinedCount: 1,
      roomId: "123456",
      roomPass: "WIN",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(9000),
      updatedAt: pastDate(9000),
    });
    await db.collection("registrations").doc(`lw_final_${ALICE_UID}`).set({
      matchId: "lw_final",
      userId: ALICE_UID,
      ign: "AliceWinner",
      gameUid: "777888999",
      phone: "9876543210",
      entryPaid: 50,
      createdAt: pastDate(8000),
    });
  });

  // Non-admin player cannot mark themselves winner or edit prizeWon
  await assertFails(
    aliceDb.collection("registrations").doc(`lw_final_${ALICE_UID}`).update({
      isWinner: true,
      prizeWon: 500,
    })
  );

  // Admin atomically marks Alice as Winner (4 kills: ₹80 + ₹40 = ₹120) and marks match COMPLETED
  const settleBatch = adminDb.batch();
  settleBatch.update(adminDb.collection("registrations").doc(`lw_final_${ALICE_UID}`), {
    kills: 4,
    prizeWon: 120,
    isWinner: true,
    payoutNote: "Winner • 4 Kills",
    paidAt: pastDate(1000),
  });
  settleBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    wallet: 130,
    updatedAt: pastDate(1000),
  });
  settleBatch.update(adminDb.collection("matches").doc("lw_final"), {
    totalPrizePaid: 120,
    winnerSummary: "AliceWinner (₹120)",
    status: "COMPLETED",
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(settleBatch.commit());

  // Signed-in player can query COMPLETED matches to see match results
  await assertSucceeds(aliceDb.collection("matches").where("status", "==", "COMPLETED").get());
});

test("Player transaction get() on non-existent own registration & referral succeeds while probing others fails", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("matches").doc("custom_room_99").set({
      title: "Custom Room #99",
      game: "Free Fire MAX",
      matchMode: "Custom",
      teamFormat: "4vs4",
      matchTime: "9:00 PM",
      mapName: "Bermuda",
      entry: 0,
      perKill: 0,
      prize: 100,
      slots: 8,
      joinedCount: 0,
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Reading own non-existent registration before join (just like runTransaction) succeeds
  await assertSucceeds(bobDb.collection("registrations").doc(`custom_room_99_${BOB_UID}`).get());
  // Reading own non-existent referral before claiming succeeds
  await assertSucceeds(bobDb.collection("referrals").doc(BOB_UID).get());
  // Admin reading non-existent registration succeeds
  await assertSucceeds(adminDb.collection("registrations").doc(`custom_room_99_${BOB_UID}`).get());

  // Probing someone else's non-existent registration or referral MUST fail
  await assertFails(bobDb.collection("registrations").doc(`custom_room_99_${ALICE_UID}`).get());
  await assertFails(bobDb.collection("referrals").doc(ALICE_UID).get());
  // Alice reading Bob's non-existent registration fails
  await assertFails(aliceDb.collection("registrations").doc(`custom_room_99_${BOB_UID}`).get());
});

test("Players can book specific numbered slots with custom IGN while duplicate slots and tampering fail", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceProfile",
      gameUid: "111222333",
      phone: "9876500001",
      wallet: 100,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      ign: "BobProfile",
      gameUid: "444555666",
      phone: "9876500002",
      wallet: 100,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Admin creates a 48-slot match with empty takenSlots
  await assertSucceeds(
    adminDb.collection("matches").doc("slot_room_48").set({
      title: "Bermuda Full Map #1",
      game: "Free Fire MAX",
      matchMode: "Custom",
      teamFormat: "Full Map",
      matchTime: "10:00 PM",
      mapName: "Bermuda",
      entry: 20,
      perKill: 15,
      prize: 600,
      slots: 48,
      joinedCount: 0,
      takenSlots: [],
      rules: "+ID LEVEL 40+ ALLOWED\n-M79 LAUNCHER BAN",
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(9000),
      updatedAt: pastDate(9000),
    })
  );

  // Alice books Slot #23 with her exact Free Fire IGN for room verification
  const aliceJoin = aliceDb.batch();
  aliceJoin.set(aliceDb.collection("registrations").doc(`slot_room_48_${ALICE_UID}`), {
    matchId: "slot_room_48",
    userId: ALICE_UID,
    ign: "FF_King_23",
    gameUid: "111222333",
    phone: "9876500001",
    entryPaid: 20,
    slotNumber: 23,
    createdAt: pastDate(7000),
  });
  aliceJoin.update(aliceDb.collection("matches").doc("slot_room_48"), {
    joinedCount: 1,
    takenSlots: [23],
    updatedAt: pastDate(7000),
  });
  aliceJoin.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 80,
    updatedAt: pastDate(7000),
  });
  await assertSucceeds(aliceJoin.commit());

  // Bob CANNOT book already-taken Slot #23
  const bobDupSlot = bobDb.batch();
  bobDupSlot.set(bobDb.collection("registrations").doc(`slot_room_48_${BOB_UID}`), {
    matchId: "slot_room_48",
    userId: BOB_UID,
    ign: "BobRoomIGN",
    gameUid: "444555666",
    phone: "9876500002",
    entryPaid: 20,
    slotNumber: 23,
    createdAt: pastDate(6000),
  });
  bobDupSlot.update(bobDb.collection("matches").doc("slot_room_48"), {
    joinedCount: 2,
    takenSlots: [23, 24],
    updatedAt: pastDate(6000),
  });
  bobDupSlot.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 80,
    updatedAt: pastDate(6000),
  });
  await assertFails(bobDupSlot.commit());

  // Bob CANNOT tamper takenSlots by dropping Alice's Slot #23
  const bobDropSlot = bobDb.batch();
  bobDropSlot.set(bobDb.collection("registrations").doc(`slot_room_48_${BOB_UID}`), {
    matchId: "slot_room_48",
    userId: BOB_UID,
    ign: "BobRoomIGN",
    gameUid: "444555666",
    phone: "9876500002",
    entryPaid: 20,
    slotNumber: 24,
    createdAt: pastDate(5500),
  });
  bobDropSlot.update(bobDb.collection("matches").doc("slot_room_48"), {
    joinedCount: 2,
    takenSlots: [24],
    updatedAt: pastDate(5500),
  });
  bobDropSlot.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 80,
    updatedAt: pastDate(5500),
  });
  await assertFails(bobDropSlot.commit());

  // Bob CANNOT pick out-of-range Slot #49
  const bobOutOfRange = bobDb.batch();
  bobOutOfRange.set(bobDb.collection("registrations").doc(`slot_room_48_${BOB_UID}`), {
    matchId: "slot_room_48",
    userId: BOB_UID,
    ign: "BobRoomIGN",
    gameUid: "444555666",
    phone: "9876500002",
    entryPaid: 20,
    slotNumber: 49,
    createdAt: pastDate(5200),
  });
  bobOutOfRange.update(bobDb.collection("matches").doc("slot_room_48"), {
    joinedCount: 2,
    takenSlots: [23, 49],
    updatedAt: pastDate(5200),
  });
  bobOutOfRange.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 80,
    updatedAt: pastDate(5200),
  });
  await assertFails(bobOutOfRange.commit());

  // Bob successfully books open Slot #24
  const bobValidSlot = bobDb.batch();
  bobValidSlot.set(bobDb.collection("registrations").doc(`slot_room_48_${BOB_UID}`), {
    matchId: "slot_room_48",
    userId: BOB_UID,
    ign: "BobRoomIGN",
    gameUid: "444555666",
    phone: "9876500002",
    entryPaid: 20,
    slotNumber: 24,
    createdAt: pastDate(5000),
  });
  bobValidSlot.update(bobDb.collection("matches").doc("slot_room_48"), {
    joinedCount: 2,
    takenSlots: [23, 24],
    updatedAt: pastDate(5000),
  });
  bobValidSlot.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 80,
    updatedAt: pastDate(5000),
  });
  await assertSucceeds(bobValidSlot.commit());
});

test("Add Money Offer settings and admin-only deposit bonusAmount rules are enforced", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 50,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Admin cannot set depositBonusPercent > 100
  await assertFails(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      depositBonusPercent: 150,
      depositOfferMinAmount: 100,
      depositOfferLabel: "Too High Offer",
      updatedAt: pastDate(9000),
    })
  );

  // Admin configures valid 10% Add Money Offer for ₹100+ deposits
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      depositBonusPercent: 10,
      depositOfferMinAmount: 100,
      depositOfferLabel: "Diwali Offer: +10% Extra!",
      updatedAt: pastDate(8000),
    })
  );

  // Player CANNOT self-assign bonusAmount when submitting a deposit request
  await assertFails(
    aliceDb.collection("deposits").doc("dep_forged_bonus").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 200,
      bonusAmount: 20,
      utr: "112233445566",
      status: "Pending",
      createdAt: pastDate(7000),
      updatedAt: pastDate(7000),
    })
  );

  // Player submits clean ₹200 deposit request
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_offer_1").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 200,
      utr: "112233445566",
      status: "Pending",
      createdAt: pastDate(6000),
      updatedAt: pastDate(6000),
    })
  );

  // Admin approves deposit with excessive bonusAmount (> deposit.amount) -> rejected
  await assertFails(
    adminDb.collection("deposits").doc("dep_offer_1").update({
      status: "Approved",
      bonusAmount: 250,
      updatedAt: pastDate(5000),
    })
  );

  // Admin approves ₹200 deposit + ₹20 offer bonus (total wallet 50 -> 270) atomically
  const approveOfferBatch = adminDb.batch();
  approveOfferBatch.update(adminDb.collection("deposits").doc("dep_offer_1"), {
    status: "Approved",
    bonusAmount: 20,
    updatedAt: pastDate(4000),
  });
  approveOfferBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    wallet: 270,
    updatedAt: pastDate(4000),
  });
  await assertSucceeds(approveOfferBatch.commit());

  // Rejected deposit cannot carry a non-zero bonusAmount
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_offer_2").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 100,
      utr: "998877665544",
      status: "Pending",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );
  await assertFails(
    adminDb.collection("deposits").doc("dep_offer_2").update({
      status: "Rejected",
      bonusAmount: 10,
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    adminDb.collection("deposits").doc("dep_offer_2").update({
      status: "Rejected",
      bonusAmount: 0,
      updatedAt: pastDate(1000),
    })
  );
});

test("Deposited & Bonus money must be played to win before withdrawal (winningBalance lifecycle)", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  // Alice has ₹100 Deposited (winningBalance = 0) and joins a ₹50 match -> wins ₹120
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 100,
      winningBalance: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("matches").doc("play_to_win").set({
      title: "Play To Win #1",
      game: "Free Fire MAX",
      matchMode: "Custom",
      teamFormat: "4vs4",
      matchTime: "9:00 PM",
      mapName: "Bermuda",
      entry: 50,
      perKill: 10,
      prize: 200,
      slots: 8,
      joinedCount: 0,
      takenSlots: [],
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(9000),
      updatedAt: pastDate(9000),
    });
  });

  // Cannot withdraw ₹50 before winning
  const blockedWd = aliceDb.batch();
  blockedWd.set(aliceDb.collection("withdrawals").doc("wd_before_win"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 50,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(8000),
    updatedAt: pastDate(8000),
  });
  blockedWd.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 50,
    updatedAt: pastDate(8000),
  });
  await assertFails(blockedWd.commit());

  // Alice joins match (₹50 deducted from Deposited, wallet = 50, winningBalance = 0)
  const joinBatch = aliceDb.batch();
  joinBatch.set(aliceDb.collection("registrations").doc(`play_to_win_${ALICE_UID}`), {
    matchId: "play_to_win",
    userId: ALICE_UID,
    ign: "AliceFF",
    gameUid: "99887766",
    phone: "9876543210",
    entryPaid: 50,
    slotNumber: 1,
    createdAt: pastDate(7000),
  });
  joinBatch.update(aliceDb.collection("matches").doc("play_to_win"), {
    joinedCount: 1,
    takenSlots: [1],
    updatedAt: pastDate(7000),
  });
  joinBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 50,
    winningBalance: 0,
    updatedAt: pastDate(7000),
  });
  await assertSucceeds(joinBatch.commit());

  // Admin credits ₹120 match prize -> wallet = 170, winningBalance = 120
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      wallet: 170,
      winningBalance: 120,
      updatedAt: pastDate(6000),
    })
  );

  // Alice CANNOT withdraw ₹150 (total wallet is 170, but winningBalance is only 120!)
  const overWinWd = aliceDb.batch();
  overWinWd.set(aliceDb.collection("withdrawals").doc("wd_over_win"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 150,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
  });
  overWinWd.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 20,
    winningBalance: 0,
    updatedAt: pastDate(5000),
  });
  await assertFails(overWinWd.commit());

  // Alice CAN withdraw ₹120 (from winningBalance 120 -> 0; remaining ₹50 stays unwithdrawable deposit)
  const validWinWd = aliceDb.batch();
  validWinWd.set(aliceDb.collection("withdrawals").doc("wd_valid_win"), {
    userId: ALICE_UID,
    phone: "9876543210",
    ign: "AliceFF",
    amount: 120,
    upiId: "alice@ybl",
    status: "Pending",
    createdAt: pastDate(4000),
    updatedAt: pastDate(4000),
  });
  validWinWd.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 50,
    winningBalance: 0,
    updatedAt: pastDate(4000),
  });
  await assertSucceeds(validWinWd.commit());
});

test("appInstalls tracks unique devices securely with admin-only listing", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();

  // Unauthenticated cannot create or list appInstalls
  await assertFails(unauthDb.collection("appInstalls").get());
  await assertFails(
    unauthDb.collection("appInstalls").doc("inst_unauth_1").set({
      installId: "inst_unauth_1",
      userId: ALICE_UID,
      deviceModel: "Xiaomi Redmi",
      appVersion: "1.0",
      firstSeenAt: pastDate(5000),
      lastActiveAt: pastDate(5000),
    })
  );

  // Alice cannot spoof Bob's userId or mismatch doc ID
  await assertFails(
    aliceDb.collection("appInstalls").doc("inst_alice_1").set({
      installId: "inst_alice_1",
      userId: BOB_UID,
      deviceModel: "Xiaomi Redmi",
      appVersion: "1.0",
      firstSeenAt: pastDate(5000),
      lastActiveAt: pastDate(5000),
    })
  );
  await assertFails(
    aliceDb.collection("appInstalls").doc("inst_alice_1").set({
      installId: "wrong_id",
      userId: ALICE_UID,
      deviceModel: "Xiaomi Redmi",
      appVersion: "1.0",
      firstSeenAt: pastDate(5000),
      lastActiveAt: pastDate(5000),
    })
  );

  // Alice creates her own device install record
  await assertSucceeds(
    aliceDb.collection("appInstalls").doc("inst_alice_1").set({
      installId: "inst_alice_1",
      userId: ALICE_UID,
      deviceModel: "Xiaomi Redmi",
      appVersion: "1.0",
      firstSeenAt: pastDate(6000),
      lastActiveAt: pastDate(6000),
    })
  );

  // Alice can update lastActiveAt while preserving firstSeenAt
  await assertSucceeds(
    aliceDb.collection("appInstalls").doc("inst_alice_1").update({
      userId: ALICE_UID,
      deviceModel: "Xiaomi Redmi Note 12",
      appVersion: "1.0",
      lastActiveAt: pastDate(3000),
    })
  );

  // Alice cannot mutate immutable firstSeenAt
  await assertFails(
    aliceDb.collection("appInstalls").doc("inst_alice_1").update({
      firstSeenAt: pastDate(1000),
      lastActiveAt: pastDate(1000),
    })
  );

  // Cross-user read/update/list denied
  await assertFails(bobDb.collection("appInstalls").doc("inst_alice_1").get());
  await assertFails(
    bobDb.collection("appInstalls").doc("inst_alice_1").update({
      userId: BOB_UID,
      deviceModel: "Hijacked",
      appVersion: "1.0",
      lastActiveAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("appInstalls").get());

  // Admin can list all installed devices
  await assertSucceeds(adminDb.collection("appInstalls").get());
});

test("Ludo Rooms: atomic create, join, active-turn enforcement, cheat-proof win payout & cancel refund", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceFF",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 100,
      winningBalance: 20,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobGamer",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 100,
      winningBalance: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();

  // 1. Alice cannot create a cash room with inflated prizePool or without deducting wallet
  await assertFails(
    aliceDb.collection("ludoRooms").doc("room_bad_prize").set({
      roomCode: "LUDO01",
      hostUid: ALICE_UID,
      hostIgn: "AliceFF",
      guestUid: "",
      guestIgn: "",
      entry: 50,
      prizePool: 500,
      status: "WAITING",
      turnSlot: 0,
      diceValue: 0,
      awaitingMove: false,
      consecutiveSixes: 0,
      hostTokens: [0, 0, 0, 0],
      guestTokens: [0, 0, 0, 0],
      lastAction: "Created",
      winnerUid: "",
      winnerIgn: "",
      forfeitByUid: "",
      prizePaid: false,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // 2. Alice creates cash room atomically (entry ₹50 -> prizePool ₹90)
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      const userRef = aliceDb.collection("users").doc(ALICE_UID);
      const roomRef = aliceDb.collection("ludoRooms").doc("room_cash_1");
      tx.update(userRef, {
        wallet: 50,
        winningBalance: 20,
        updatedAt: pastDate(1000),
      });
      tx.set(roomRef, {
        roomCode: "LD1001",
        hostUid: ALICE_UID,
        hostIgn: "AliceFF",
        guestUid: "",
        guestIgn: "",
        entry: 50,
        prizePool: 90,
        status: "WAITING",
        turnSlot: 0,
        diceValue: 0,
        awaitingMove: false,
        consecutiveSixes: 0,
        hostTokens: [0, 0, 0, 0],
        guestTokens: [0, 0, 0, 0],
        lastAction: "Table opened for ₹50",
        winnerUid: "",
        winnerIgn: "",
        forfeitByUid: "",
        prizePaid: false,
        createdAt: pastDate(1000),
        updatedAt: pastDate(1000),
      });
    })
  );

  // 3. Alice can cancel her WAITING room and receive exact ₹50 refund atomically
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      const userRef = aliceDb.collection("users").doc(ALICE_UID);
      const roomRef = aliceDb.collection("ludoRooms").doc("room_cash_1");
      tx.update(userRef, {
        wallet: 100,
        lastLudoRoomId: "room_cash_1",
        updatedAt: pastDate(500),
      });
      tx.update(roomRef, {
        status: "CANCELLED",
        lastAction: "Cancelled by host",
        updatedAt: pastDate(500),
      });
    })
  );

  // 4. Create second room for live match & win payout test
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      tx.update(aliceDb.collection("users").doc(ALICE_UID), {
        wallet: 50,
        winningBalance: 20,
        updatedAt: pastDate(400),
      });
      tx.set(aliceDb.collection("ludoRooms").doc("room_cash_2"), {
        roomCode: "LD2002",
        hostUid: ALICE_UID,
        hostIgn: "AliceFF",
        guestUid: "",
        guestIgn: "",
        entry: 50,
        prizePool: 90,
        status: "WAITING",
        turnSlot: 0,
        diceValue: 0,
        awaitingMove: false,
        consecutiveSixes: 0,
        hostTokens: [0, 0, 0, 0],
        guestTokens: [0, 0, 0, 0],
        lastAction: "Waiting",
        winnerUid: "",
        winnerIgn: "",
        forfeitByUid: "",
        prizePaid: false,
        createdAt: pastDate(400),
        updatedAt: pastDate(400),
      });
    })
  );

  // 5. Bob joins atomically (deducts ₹50)
  await assertSucceeds(
    bobDb.runTransaction(async (tx) => {
      tx.update(bobDb.collection("users").doc(BOB_UID), {
        wallet: 50,
        winningBalance: 0,
        updatedAt: pastDate(300),
      });
      tx.update(bobDb.collection("ludoRooms").doc("room_cash_2"), {
        guestUid: BOB_UID,
        guestIgn: "BobGamer",
        status: "PLAYING",
        turnSlot: 0,
        diceValue: 0,
        awaitingMove: false,
        consecutiveSixes: 0,
        lastAction: "BobGamer joined!",
        updatedAt: pastDate(300),
      });
    })
  );

  // 6. Outsider Charlie cannot list or update PLAYING room; Bob cannot move out of turn
  await assertFails(
    charlieDb.collection("ludoRooms").doc("room_cash_2").update({
      lastAction: "Hijacked",
      updatedAt: pastDate(250),
    })
  );
  await assertFails(
    bobDb.collection("ludoRooms").doc("room_cash_2").update({
      turnSlot: 1,
      diceValue: 6,
      awaitingMove: true,
      consecutiveSixes: 1,
      hostTokens: [0, 0, 0, 0],
      guestTokens: [1, 0, 0, 0],
      lastAction: "Cheating out of turn",
      updatedAt: pastDate(250),
    })
  );

  // 7. Alice cannot falsely claim victory without all 4 tokens at 57
  await assertFails(
    aliceDb.runTransaction(async (tx) => {
      tx.update(aliceDb.collection("users").doc(ALICE_UID), {
        wallet: 140,
        winningBalance: 110,
        lastLudoRoomId: "room_cash_2",
        updatedAt: pastDate(200),
      });
      tx.update(aliceDb.collection("ludoRooms").doc("room_cash_2"), {
        status: "COMPLETED",
        turnSlot: 0,
        diceValue: 6,
        awaitingMove: false,
        consecutiveSixes: 0,
        hostTokens: [57, 57, 57, 10],
        guestTokens: [0, 0, 0, 0],
        lastAction: "Fake win",
        winnerUid: ALICE_UID,
        winnerIgn: "AliceFF",
        forfeitByUid: "",
        prizePaid: true,
        updatedAt: pastDate(200),
      });
    })
  );

  // 8. Alice completes all 4 tokens at 57 and receives ₹90 prize into wallet & winningBalance
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      tx.update(aliceDb.collection("users").doc(ALICE_UID), {
        wallet: 140,
        winningBalance: 110,
        lastLudoRoomId: "room_cash_2",
        updatedAt: pastDate(100),
      });
      tx.update(aliceDb.collection("ludoRooms").doc("room_cash_2"), {
        status: "COMPLETED",
        turnSlot: 0,
        diceValue: 2,
        awaitingMove: false,
        consecutiveSixes: 0,
        hostTokens: [57, 57, 57, 57],
        guestTokens: [14, 0, 0, 0],
        lastAction: "AliceFF won ₹90!",
        winnerUid: ALICE_UID,
        winnerIgn: "AliceFF",
        forfeitByUid: "",
        prizePaid: true,
        updatedAt: pastDate(100),
      });
    })
  );
});

test("Ludo Slot Tournaments (1vs1, 2vs2, 3vs3, 4vs4): Admin creation and player numbered slot booking", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "LudoKingAlice",
      gameUid: "111222333",
      phone: "9876543210",
      wallet: 100,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      ign: "LudoProBob",
      gameUid: "444555666",
      phone: "9876543211",
      wallet: 100,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Admin creates a Ludo 3vs3 (6-slot) match
  await assertSucceeds(
    adminDb.collection("matches").doc("ludo_3v3_1").set({
      title: "Firebattle Ludo 3vs3",
      game: "Ludo",
      matchMode: "Ludo",
      teamFormat: "3vs3",
      matchTime: "Tonight 8:00 PM",
      mapName: "Classic Board",
      entry: 20,
      perKill: 0,
      prize: 108,
      slots: 6,
      joinedCount: 0,
      takenSlots: [],
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Alice books Team 1 Slot #2
  const aliceJoin = aliceDb.batch();
  aliceJoin.set(aliceDb.collection("registrations").doc(`ludo_3v3_1_${ALICE_UID}`), {
    matchId: "ludo_3v3_1",
    userId: ALICE_UID,
    ign: "LudoKingAlice",
    gameUid: "111222333",
    phone: "9876543210",
    entryPaid: 20,
    slotNumber: 2,
    createdAt: pastDate(3000),
  });
  aliceJoin.update(aliceDb.collection("matches").doc("ludo_3v3_1"), {
    joinedCount: 1,
    takenSlots: [2],
    updatedAt: pastDate(3000),
  });
  aliceJoin.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 80,
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(aliceJoin.commit());

  // Bob books Team 2 Slot #5
  const bobJoin = bobDb.batch();
  bobJoin.set(bobDb.collection("registrations").doc(`ludo_3v3_1_${BOB_UID}`), {
    matchId: "ludo_3v3_1",
    userId: BOB_UID,
    ign: "LudoProBob",
    gameUid: "444555666",
    phone: "9876543211",
    entryPaid: 20,
    slotNumber: 5,
    createdAt: pastDate(2000),
  });
  bobJoin.update(bobDb.collection("matches").doc("ludo_3v3_1"), {
    joinedCount: 2,
    takenSlots: [2, 5],
    updatedAt: pastDate(2000),
  });
  bobJoin.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 80,
    updatedAt: pastDate(2000),
  });
  await assertSucceeds(bobJoin.commit());
});

test("Tournament-linked In-App Ludo Boards enforce exact slot pairing and block outsiders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789", { email: "charlie@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("matches").doc("ludo_2v2_arena").set({
      title: "Ludo 2vs2 Arena #1",
      game: "Ludo",
      matchMode: "Ludo",
      teamFormat: "2vs2",
      matchTime: "Tonight 9:00 PM",
      mapName: "Classic Board",
      entry: 25,
      perKill: 0,
      prize: 90,
      slots: 4,
      joinedCount: 3,
      takenSlots: [1, 2, 3],
      roomId: "",
      roomPass: "",
      status: "LIVE",
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    // Alice = Slot 1 (Board 1 Team 1), Bob = Slot 3 (Board 1 Team 2), Charlie = Slot 2 (Board 2 Team 1)
    await db.collection("registrations").doc(`ludo_2v2_arena_${ALICE_UID}`).set({
      matchId: "ludo_2v2_arena",
      userId: ALICE_UID,
      ign: "AliceT1",
      gameUid: "111",
      phone: "9876543210",
      entryPaid: 25,
      slotNumber: 1,
      createdAt: pastDate(9000),
    });
    await db.collection("registrations").doc(`ludo_2v2_arena_${BOB_UID}`).set({
      matchId: "ludo_2v2_arena",
      userId: BOB_UID,
      ign: "BobT2",
      gameUid: "222",
      phone: "9876543211",
      entryPaid: 25,
      slotNumber: 3,
      createdAt: pastDate(9000),
    });
    await db.collection("registrations").doc("ludo_2v2_arena_charlie_789").set({
      matchId: "ludo_2v2_arena",
      userId: "charlie_789",
      ign: "CharlieT1",
      gameUid: "333",
      phone: "9876543212",
      entryPaid: 25,
      slotNumber: 2,
      createdAt: pastDate(9000),
    });
  });

  // Charlie (Slot 2 -> Board 2) CANNOT open or join Board 1
  await assertFails(
    charlieDb.collection("ludoRooms").doc("tm_ludo_2v2_arena_b1").set({
      roomCode: "TBL01",
      hostUid: "charlie_789",
      hostIgn: "CharlieT1",
      guestUid: "",
      guestIgn: "",
      entry: 0,
      prizePool: 0,
      status: "WAITING",
      turnSlot: 0,
      diceValue: 0,
      awaitingMove: false,
      consecutiveSixes: 0,
      hostTokens: [0, 0, 0, 0],
      guestTokens: [0, 0, 0, 0],
      lastAction: "Opened",
      winnerUid: "",
      winnerIgn: "",
      forfeitByUid: "",
      prizePaid: false,
      matchId: "ludo_2v2_arena",
      boardNumber: 1,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Alice (Slot 1 -> Board 1) auto-creates Board 1 deterministically
  await assertSucceeds(
    aliceDb.collection("ludoRooms").doc("tm_ludo_2v2_arena_b1").set({
      roomCode: "TBL01",
      hostUid: ALICE_UID,
      hostIgn: "AliceT1",
      guestUid: "",
      guestIgn: "",
      entry: 0,
      prizePool: 0,
      status: "WAITING",
      turnSlot: 0,
      diceValue: 0,
      awaitingMove: false,
      consecutiveSixes: 0,
      hostTokens: [0, 0, 0, 0],
      guestTokens: [0, 0, 0, 0],
      lastAction: "Board #1 ready! Waiting for Slot #3.",
      winnerUid: "",
      winnerIgn: "",
      forfeitByUid: "",
      prizePaid: false,
      matchId: "ludo_2v2_arena",
      boardNumber: 1,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Alice cannot cancel a tournament board
  await assertFails(
    aliceDb.collection("ludoRooms").doc("tm_ludo_2v2_arena_b1").update({
      status: "CANCELLED",
      lastAction: "Cancel",
      updatedAt: pastDate(3500),
    })
  );

  // Charlie (Slot 2) CANNOT join Alice's Board 1 (Slot 1 vs Slot 3)
  await assertFails(
    charlieDb.collection("ludoRooms").doc("tm_ludo_2v2_arena_b1").update({
      guestUid: "charlie_789",
      guestIgn: "CharlieT1",
      status: "PLAYING",
      turnSlot: 0,
      diceValue: 0,
      awaitingMove: false,
      consecutiveSixes: 0,
      lastAction: "Wrong seat",
      updatedAt: pastDate(3000),
    })
  );

  // Bob (Slot 3 -> Board 1) joins Alice's Board 1 cleanly
  await assertSucceeds(
    bobDb.collection("ludoRooms").doc("tm_ludo_2v2_arena_b1").update({
      guestUid: BOB_UID,
      guestIgn: "BobT2",
      status: "PLAYING",
      turnSlot: 0,
      diceValue: 0,
      awaitingMove: false,
      consecutiveSixes: 0,
      lastAction: "BobT2 joined Board #1! AliceT1 rolls first.",
      updatedAt: pastDate(2500),
    })
  );

  // Players can query live scoreboard for the match via where("matchId", "==", matchId)
  await assertSucceeds(
    charlieDb.collection("ludoRooms").where("matchId", "==", "ludo_2v2_arena").get()
  );
});

test("Admin can configure Unity Ads settings; non-admin and invalid game IDs are rejected", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  // Admin creates settings with valid Unity Ads Game ID & BP_* placement IDs
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      referralBonus: 10,
      appDownloadUrl: "https://firebattle-esports-k62s.vercel.app/Firebattle.apk",
      withdrawalFeePercent: 5,
      minWithdrawal: 50,
      sponsorTitle: "",
      sponsorSubtitle: "",
      sponsorUrl: "",
      depositBonusPercent: 0,
      depositOfferMinAmount: 0,
      depositOfferLabel: "",
      adsEnabled: true,
      adsTestMode: true,
      unityGameId: "800495828",
      unityBannerPlacementId: "BP_Banner_Android",
      unityInterstitialPlacementId: "BP_Interstitial_Android",
      updatedAt: pastDate(5000),
    })
  );

  // Invalid Unity Game ID (special chars/too short) is rejected
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      unityGameId: "bad id!",
      updatedAt: pastDate(4000),
    })
  );

  // Non-admin cannot modify settings/app
  await assertFails(
    aliceDb.collection("settings").doc("app").update({
      adsEnabled: false,
      unityGameId: "1234567",
      updatedAt: pastDate(3000),
    })
  );

  // Signed-in player can read settings/app
  await assertSucceeds(aliceDb.collection("settings").doc("app").get());
});

test("Watch Ad & Earn: first claim credits wallet Bonus only, prevents fast replay, daily overflow, and wallet tampering", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  // Seed Alice & Bob profiles and settings with ₹1/ad, max 2/day
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 10,
      winningBalance: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      ign: "BobFF",
      gameUid: "55443322",
      phone: "9123456780",
      wallet: 0,
      winningBalance: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });

  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      adsEnabled: true,
      adsTestMode: false,
      unityGameId: "800495828",
      unityBannerPlacementId: "Banner_Android",
      unityInterstitialPlacementId: "Interstitial_Android",
      unityRewardedPlacementId: "Rewarded_Android",
      adRewardAmount: 1,
      dailyAdLimit: 2,
      updatedAt: pastDate(50000),
    })
  );

  // Invalid reward amount (>10) or daily limit (>20) rejected in settings
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      adRewardAmount: 25,
      updatedAt: pastDate(45000),
    })
  );
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      dailyAdLimit: 50,
      updatedAt: pastDate(45000),
    })
  );

  // Alice cannot inflate adRewardStates without incrementing wallet atomically
  await assertFails(
    aliceDb.collection("adRewardStates").doc(ALICE_UID).set({
      userId: ALICE_UID,
      dayStartAt: pastDate(10000),
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      totalAdEarnings: 1,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(10000),
    })
  );

  // Alice cannot inflate wallet with winningBalance change during ad claim
  {
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      dayStartAt: pastDate(10000),
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      totalAdEarnings: 1,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(10000),
    });
    batch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 11,
      winningBalance: 1,
      updatedAt: pastDate(10000),
    });
    await assertFails(batch.commit());
  }

  // Alice cannot spoof reward amount (e.g. 5 instead of configured 1)
  {
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      dayStartAt: pastDate(10000),
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      totalAdEarnings: 5,
      lastRewardAmount: 5,
      lastAdRewardAt: pastDate(10000),
    });
    batch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 15,
      updatedAt: pastDate(10000),
    });
    await assertFails(batch.commit());
  }

  // Valid 1st claim (created with lastAdRewardAt 10s ago so 2nd claim can immediately test cooldown / subsequent claim)
  {
    const claimTime = pastDate(10000);
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      dayStartAt: claimTime,
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      totalAdEarnings: 1,
      lastRewardAmount: 1,
      lastAdRewardAt: claimTime,
    });
    batch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 11,
      updatedAt: claimTime,
    });
    await assertSucceeds(batch.commit());
  }

  // Valid 2nd claim (> 5s after 10s ago) reaches dailyAdLimit = 2
  {
    const secondTime = pastDate(1000);
    const batch = aliceDb.batch();
    batch.update(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      adsWatchedToday: 2,
      totalAdsWatched: 2,
      totalAdEarnings: 2,
      lastRewardAmount: 1,
      lastAdRewardAt: secondTime,
    });
    batch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 12,
      updatedAt: secondTime,
    });
    await assertSucceeds(batch.commit());
  }

  // Fast replay < 5s later (even if limit were higher) or exceeding dailyAdLimit = 2 MUST fail
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("settings").doc("app").update({
      dailyAdLimit: 5,
    });
  });
  // Bob claims with recent timestamp (<5s) -> next immediate claim must fail cooldown
  {
    const recent = pastDate(500);
    const batch = bobDb.batch();
    batch.set(bobDb.collection("adRewardStates").doc(BOB_UID), {
      userId: BOB_UID,
      dayStartAt: recent,
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      totalAdEarnings: 1,
      lastRewardAmount: 1,
      lastAdRewardAt: recent,
    });
    batch.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 1,
      updatedAt: recent,
    });
    await assertSucceeds(batch.commit());

    const tooFast = pastDate(100);
    const fastBatch = bobDb.batch();
    fastBatch.update(bobDb.collection("adRewardStates").doc(BOB_UID), {
      adsWatchedToday: 2,
      totalAdsWatched: 2,
      totalAdEarnings: 2,
      lastRewardAmount: 1,
      lastAdRewardAt: tooFast,
    });
    fastBatch.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 2,
      updatedAt: tooFast,
    });
    await assertFails(fastBatch.commit());
  }

  // Daily limit cap check: set limit back to 2 -> Alice's 3rd ad today MUST fail
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("settings").doc("app").update({
      dailyAdLimit: 2,
    });
    await ctx.firestore().collection("adRewardStates").doc(ALICE_UID).update({
      lastAdRewardAt: pastDate(10000),
    });
  });
  {
    const thirdBatch = aliceDb.batch();
    thirdBatch.update(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      adsWatchedToday: 3,
      totalAdsWatched: 3,
      totalAdEarnings: 3,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(500),
    });
    thirdBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 13,
      updatedAt: pastDate(500),
    });
    await assertFails(thirdBatch.commit());
  }

  // 12:00 AM IST midnight reset check (even if previous day's ads were watched at 11:55 PM IST, not 24h ago)
  {
    const IST_OFFSET_MS = 19800000;
    const DAY_MS = 86400000;
    const todayIstDay = Math.floor((Date.now() + IST_OFFSET_MS) / DAY_MS);
    const todayIstMidnightMs = todayIstDay * DAY_MS - IST_OFFSET_MS;
    const yesterdayLateIst = new Date(todayIstMidnightMs - 5 * 60 * 1000); // Yesterday 11:55 PM IST

    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      await ctx.firestore().collection("adRewardStates").doc(ALICE_UID).update({
        dayStartAt: yesterdayLateIst,
        adsWatchedToday: 2,
        totalAdsWatched: 2,
        totalAdEarnings: 2,
        lastAdRewardAt: new Date(todayIstMidnightMs - 60 * 1000),
      });
    });

    // Attempting reset while keeping dayStartAt backdated to yesterday MUST fail
    const badResetBatch = aliceDb.batch();
    badResetBatch.update(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      dayStartAt: yesterdayLateIst,
      adsWatchedToday: 1,
      totalAdsWatched: 3,
      totalAdEarnings: 3,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(500),
    });
    badResetBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 13,
      updatedAt: pastDate(500),
    });
    await assertFails(badResetBatch.commit());

    // Valid new-day claim after 12:00 AM IST resets adsWatchedToday to 1 and sets dayStartAt to today's IST day
    const resetClaimAt = pastDate(10000);
    const validResetBatch = aliceDb.batch();
    validResetBatch.update(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      dayStartAt: resetClaimAt,
      adsWatchedToday: 1,
      totalAdsWatched: 3,
      totalAdEarnings: 3,
      lastRewardAmount: 1,
      lastAdRewardAt: resetClaimAt,
    });
    validResetBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 13,
      updatedAt: resetClaimAt,
    });
    await assertSucceeds(validResetBatch.commit());

    // Double-reset on the same IST day MUST fail
    const doubleResetBatch = aliceDb.batch();
    doubleResetBatch.update(aliceDb.collection("adRewardStates").doc(ALICE_UID), {
      dayStartAt: pastDate(500),
      adsWatchedToday: 1,
      totalAdsWatched: 4,
      totalAdEarnings: 4,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(500),
    });
    doubleResetBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 14,
      updatedAt: pastDate(500),
    });
    await assertFails(doubleResetBatch.commit());
  }

  // Bob cannot read or modify Alice's adRewardStates
  await assertFails(bobDb.collection("adRewardStates").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("adRewardStates").get());
});

test("Daily Check-in Streak & Lucky Spin: enforces 20h check-in, Day 7 reward, 48h reset, spin limits, and Bonus-only credit", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "AliceFF",
      gameUid: "99887766",
      phone: "9876543210",
      wallet: 10,
      winningBalance: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@test.com",
      ign: "BobFF",
      gameUid: "55443322",
      phone: "9123456780",
      wallet: 0,
      winningBalance: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });

  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      adsEnabled: true,
      unityGameId: "800495828",
      dailyStreakEnabled: true,
      dailyStreakBaseReward: 1,
      dailyStreakDay7Reward: 10,
      spinEnabled: true,
      dailyFreeSpins: 1,
      dailyAdSpins: 2,
      spinMaxReward: 10,
      updatedAt: pastDate(50000),
    })
  );

  // Invalid settings bounds rejected
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      dailyStreakBaseReward: 99,
      updatedAt: pastDate(45000),
    })
  );
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      dailyAdSpins: 50,
      updatedAt: pastDate(45000),
    })
  );

  // Alice cannot spoof Day 1 check-in amount (₹10 instead of ₹1)
  {
    const now = pastDate(10000);
    const badBatch = aliceDb.batch();
    badBatch.set(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      streakCount: 1,
      lastCheckInAt: now,
      totalCheckIns: 1,
      totalStreakEarnings: 10,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 10,
      lastClaimAt: now,
      totalClaimCount: 1,
    });
    badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 20,
      updatedAt: now,
    });
    await assertFails(badBatch.commit());
  }

  // Alice cannot touch winningBalance during daily check-in
  {
    const now = pastDate(10000);
    const badBatch = aliceDb.batch();
    badBatch.set(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      streakCount: 1,
      lastCheckInAt: now,
      totalCheckIns: 1,
      totalStreakEarnings: 1,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 1,
      lastClaimAt: now,
      totalClaimCount: 1,
    });
    badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 11,
      winningBalance: 1,
      updatedAt: now,
    });
    await assertFails(badBatch.commit());
  }

  // Valid Day 1 Check-In (wallet 10 -> 11)
  {
    const t1 = pastDate(10000);
    const okBatch = aliceDb.batch();
    okBatch.set(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      streakCount: 1,
      lastCheckInAt: t1,
      totalCheckIns: 1,
      totalStreakEarnings: 1,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 1,
      lastClaimAt: t1,
      totalClaimCount: 1,
    });
    okBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 11,
      updatedAt: t1,
    });
    await assertSucceeds(okBatch.commit());
  }

  // Second check-in < 20h later MUST fail
  {
    const tooEarly = pastDate(1000);
    const earlyBatch = aliceDb.batch();
    earlyBatch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      streakCount: 2,
      lastCheckInAt: tooEarly,
      totalCheckIns: 2,
      totalStreakEarnings: 3,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 2,
      lastClaimAt: tooEarly,
      totalClaimCount: 2,
    });
    earlyBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 13,
      updatedAt: tooEarly,
    });
    await assertFails(earlyBatch.commit());
  }

  // Valid Free Spin #1 on same day after check-in (₹3 bonus, wallet 11 -> 14)
  {
    const spinTime = pastDate(2000);
    const spinBatch = aliceDb.batch();
    spinBatch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      spinDayStartAt: spinTime,
      freeSpinsToday: 1,
      adSpinsToday: 0,
      totalSpins: 1,
      totalSpinEarnings: 3,
      lastClaimType: "SPIN_FREE",
      lastClaimAmount: 3,
      lastClaimAt: spinTime,
      totalClaimCount: 2,
    });
    spinBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 14,
      updatedAt: spinTime,
    });
    await assertSucceeds(spinBatch.commit());
  }

  // Exceeding dailyFreeSpins (2nd free spin) MUST fail
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("dailyBonusStates").doc(ALICE_UID).update({
      lastClaimAt: pastDate(10000),
    });
  });
  {
    const t2 = pastDate(1000);
    const extraFreeBatch = aliceDb.batch();
    extraFreeBatch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      freeSpinsToday: 2,
      totalSpins: 2,
      totalSpinEarnings: 5,
      lastClaimType: "SPIN_FREE",
      lastClaimAmount: 2,
      lastClaimAt: t2,
      totalClaimCount: 3,
    });
    extraFreeBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 16,
      updatedAt: t2,
    });
    await assertFails(extraFreeBatch.commit());
  }

  // Valid Ad-Unlocked Spin #1 (₹5 bonus, wallet 14 -> 19)
  {
    const adSpinTime = pastDate(1000);
    const adSpinBatch = aliceDb.batch();
    adSpinBatch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      adSpinsToday: 1,
      totalSpins: 2,
      totalSpinEarnings: 8,
      lastClaimType: "SPIN_AD",
      lastClaimAmount: 5,
      lastClaimAt: adSpinTime,
      totalClaimCount: 3,
    });
    adSpinBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 19,
      updatedAt: adSpinTime,
    });
    await assertSucceeds(adSpinBatch.commit());
  }

  // Spin prize > spinMaxReward (₹25 > ₹10) MUST fail
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("dailyBonusStates").doc(ALICE_UID).update({
      lastClaimAt: pastDate(10000),
    });
  });
  {
    const tBadPrize = pastDate(1000);
    const badPrizeBatch = aliceDb.batch();
    badPrizeBatch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      adSpinsToday: 2,
      totalSpins: 3,
      totalSpinEarnings: 33,
      lastClaimType: "SPIN_AD",
      lastClaimAmount: 25,
      lastClaimAt: tBadPrize,
      totalClaimCount: 4,
    });
    badPrizeBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 44,
      updatedAt: tBadPrize,
    });
    await assertFails(badPrizeBatch.commit());
  }

  // Push Alice's lastCheckInAt back 22h & streakCount to 6 -> Day 7 Check-In credits ₹10 (wallet 19 -> 29)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("dailyBonusStates").doc(ALICE_UID).update({
      streakCount: 6,
      lastCheckInAt: pastDate(22 * 60 * 60 * 1000),
      lastClaimAt: pastDate(10000),
    });
  });
  {
    const day7Time = pastDate(1000);
    const day7Batch = aliceDb.batch();
    day7Batch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      streakCount: 7,
      lastCheckInAt: day7Time,
      totalCheckIns: 2,
      totalStreakEarnings: 11,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 10,
      lastClaimAt: day7Time,
      totalClaimCount: 4,
    });
    day7Batch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 29,
      updatedAt: day7Time,
    });
    await assertSucceeds(day7Batch.commit());
  }

  // Bob creates dailyBonusStates via Spin FIRST (when adRewardStates/{BOB_UID} does not exist)
  {
    const bobSpinTime = pastDate(10000);
    const bobBatch = bobDb.batch();
    bobBatch.set(bobDb.collection("dailyBonusStates").doc(BOB_UID), {
      userId: BOB_UID,
      streakCount: 0,
      totalCheckIns: 0,
      totalStreakEarnings: 0,
      spinDayStartAt: bobSpinTime,
      freeSpinsToday: 1,
      adSpinsToday: 0,
      totalSpins: 1,
      totalSpinEarnings: 2,
      lastClaimType: "SPIN_FREE",
      lastClaimAmount: 2,
      lastClaimAt: bobSpinTime,
      totalClaimCount: 1,
    });
    bobBatch.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 2,
      updatedAt: bobSpinTime,
    });
    await assertSucceeds(bobBatch.commit());
  }

  // Cross-user isolation
  await assertFails(bobDb.collection("dailyBonusStates").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("dailyBonusStates").get());
});

test("Install & Earn Tasks: admin manages offers, players submit proof claims & get atomic bonus approval", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Seed Alice & Bob profiles
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceFF",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 10,
      winningBalance: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobFF",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 5,
      winningBalance: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });

  // Admin can save settings with tasksEnabled + offerwallUrl macro
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "owner@upi",
      upiName: "Firebattle",
      adminPhone: "9999999999",
      tasksEnabled: true,
      offerwallUrl: "https://offers.example.com/wall?uid={USER_ID}",
      updatedAt: pastDate(5000),
    })
  );

  // Invalid offerwallUrl scheme MUST fail
  await assertFails(
    adminDb.collection("settings").doc("app").update({
      offerwallUrl: "ftp://bad-scheme.com",
      updatedAt: pastDate(4000),
    })
  );

  // Player CANNOT create an AppTask
  await assertFails(
    aliceDb.collection("appTasks").doc("task_fake").set({
      title: "Fake App",
      description: "Install and register",
      actionUrl: "https://example.com/app",
      rewardBonus: 20,
      proofHint: "Registered Phone",
      badge: "NEW",
      active: true,
      approvedCount: 0,
      createdBy: ALICE_UID,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Admin creates an active task and a paused task
  await assertSucceeds(
    adminDb.collection("appTasks").doc("task_1").set({
      title: "Partner Cash App",
      description: "Install app, sign up with mobile & verify OTP",
      actionUrl: "https://partner.example.com/install?ref=firebattle",
      rewardBonus: 15,
      proofHint: "Registered mobile last 4 digits or username",
      badge: "HOT",
      active: true,
      approvedCount: 0,
      createdBy: ADMIN_UID,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    adminDb.collection("appTasks").doc("task_paused").set({
      title: "Paused Offer",
      description: "Temporarily paused partner campaign",
      actionUrl: "https://partner.example.com/paused",
      rewardBonus: 25,
      proofHint: "Order ID",
      badge: "PAUSED",
      active: false,
      approvedCount: 0,
      createdBy: ADMIN_UID,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Player can list active tasks, cannot list inactive tasks unfiltered
  await assertSucceeds(aliceDb.collection("appTasks").where("active", "==", true).get());
  await assertFails(aliceDb.collection("appTasks").get());

  // Player cannot submit claim for paused task
  await assertFails(
    aliceDb.collection("taskClaims").doc(`task_paused_${ALICE_UID}`).set({
      taskId: "task_paused",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876543210",
      taskTitle: "Paused Offer",
      rewardBonus: 25,
      proofText: "Reg 9876",
      status: "Pending",
      adminNote: "",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Player cannot spoof rewardBonus higher than task.rewardBonus
  await assertFails(
    aliceDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`).set({
      taskId: "task_1",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876543210",
      taskTitle: "Partner Cash App",
      rewardBonus: 200,
      proofText: "Mobile 3210",
      status: "Pending",
      adminNote: "",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Valid Pending claim creation by Alice
  await assertSucceeds(
    aliceDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`).set({
      taskId: "task_1",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876543210",
      taskTitle: "Partner Cash App",
      rewardBonus: 15,
      proofText: "Registered mobile 3210",
      status: "Pending",
      adminNote: "",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Cross-user isolation on claims: Bob cannot read or list all claims, only his own
  await assertFails(bobDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`).get());
  await assertFails(bobDb.collection("taskClaims").get());
  await assertSucceeds(aliceDb.collection("taskClaims").where("userId", "==", ALICE_UID).get());

  // Player cannot self-approve claim
  await assertFails(
    aliceDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`).update({
      status: "Approved",
      updatedAt: pastDate(2000),
    })
  );

  // Admin rejects claim first with note, then Alice retries with updated proof
  await assertSucceeds(
    adminDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`).update({
      status: "Rejected",
      adminNote: "Wrong mobile digits, enter full username",
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`).update({
      proofText: "Username alice_pro_99",
      status: "Pending",
      adminNote: "",
      updatedAt: pastDate(2000),
    })
  );

  // Admin approves claim atomically: claim Approved + Alice wallet +15 + task approvedCount +1
  const approveBatch = adminDb.batch();
  const approveTime = pastDate(1000);
  approveBatch.update(adminDb.collection("taskClaims").doc(`task_1_${ALICE_UID}`), {
    status: "Approved",
    adminNote: "Verified partner registration",
    updatedAt: approveTime,
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    wallet: 25,
    updatedAt: approveTime,
  });
  approveBatch.update(adminDb.collection("appTasks").doc("task_1"), {
    approvedCount: 1,
    updatedAt: approveTime,
  });
  await assertSucceeds(approveBatch.commit());
});

test("Daily Mystery Scratch Card: create, legacy-doc update, cooldown & tamper protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceFF",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 10,
      winningBalance: 0,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
    // Legacy Bob bonus state created before scratch fields existed
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobFF",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 20,
      winningBalance: 0,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
    await db.collection("dailyBonusStates").doc(BOB_UID).set({
      userId: BOB_UID,
      streakCount: 1,
      lastCheckInAt: pastDate(90000),
      totalCheckIns: 1,
      totalStreakEarnings: 1,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 1,
      lastClaimAt: pastDate(90000),
      totalClaimCount: 1,
    });
  });

  // Tampered scratch amount > 10 MUST fail
  const badBatch = aliceDb.batch();
  const t0 = pastDate(5000);
  badBatch.set(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
    userId: ALICE_UID,
    streakCount: 0,
    totalCheckIns: 0,
    totalStreakEarnings: 0,
    freeSpinsToday: 0,
    adSpinsToday: 0,
    totalSpins: 0,
    totalSpinEarnings: 0,
    scratchDayStartAt: t0,
    scratchesToday: 1,
    totalScratches: 1,
    totalScratchEarnings: 25,
    lastClaimType: "SCRATCH_FREE",
    lastClaimAmount: 25,
    lastClaimAt: t0,
    totalClaimCount: 1,
  });
  badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 35,
    updatedAt: t0,
  });
  await assertFails(badBatch.commit());

  // Valid first scratch card create by Alice (+₹4)
  const createBatch = aliceDb.batch();
  const t1 = pastDate(4000);
  createBatch.set(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
    userId: ALICE_UID,
    streakCount: 0,
    totalCheckIns: 0,
    totalStreakEarnings: 0,
    freeSpinsToday: 0,
    adSpinsToday: 0,
    totalSpins: 0,
    totalSpinEarnings: 0,
    scratchDayStartAt: t1,
    scratchesToday: 1,
    totalScratches: 1,
    totalScratchEarnings: 4,
    lastClaimType: "SCRATCH_FREE",
    lastClaimAmount: 4,
    lastClaimAt: t1,
    totalClaimCount: 1,
  });
  createBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 14,
    updatedAt: t1,
  });
  await assertSucceeds(createBatch.commit());

  // Second scratch inside 24h cooldown MUST fail
  const repeatBatch = aliceDb.batch();
  const t2 = pastDate(1000);
  repeatBatch.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
    scratchDayStartAt: t2,
    scratchesToday: 1,
    totalScratches: 2,
    totalScratchEarnings: 7,
    lastClaimType: "SCRATCH_FREE",
    lastClaimAmount: 3,
    lastClaimAt: t2,
    totalClaimCount: 2,
  });
  repeatBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 17,
    updatedAt: t2,
  });
  await assertFails(repeatBatch.commit());

  // Legacy dailyBonusStates doc without scratch fields CAN scratch cleanly (+₹5)
  const bobBatch = bobDb.batch();
  const t3 = pastDate(2000);
  bobBatch.update(bobDb.collection("dailyBonusStates").doc(BOB_UID), {
    scratchDayStartAt: t3,
    scratchesToday: 1,
    totalScratches: 1,
    totalScratchEarnings: 5,
    lastClaimType: "SCRATCH_FREE",
    lastClaimAmount: 5,
    lastClaimAt: t3,
    totalClaimCount: 2,
  });
  bobBatch.update(bobDb.collection("users").doc(BOB_UID), {
    wallet: 25,
    updatedAt: t3,
  });
  await assertSucceeds(bobBatch.commit());
});

test("Squad Referral Milestones: enforces referralCount, fixed tier bonus & prevents duplicates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceFF",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 20,
      winningBalance: 0,
      referralCount: 2,
      referralEarnings: 20,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
  });

  // Cannot claim tier 3 when referralCount == 2
  const tooHighBatch = aliceDb.batch();
  const t0 = pastDate(4000);
  tooHighBatch.set(aliceDb.collection("referralMilestones").doc(`${ALICE_UID}_3`), {
    userId: ALICE_UID,
    tier: 3,
    bonusAmount: 20,
    referralCountAtClaim: 2,
    createdAt: t0,
  });
  tooHighBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 40,
    updatedAt: t0,
  });
  await assertFails(tooHighBatch.commit());

  // Cannot spoof bonusAmount for tier 1 (must be 5)
  const badBonusBatch = aliceDb.batch();
  badBonusBatch.set(aliceDb.collection("referralMilestones").doc(`${ALICE_UID}_1`), {
    userId: ALICE_UID,
    tier: 1,
    bonusAmount: 50,
    referralCountAtClaim: 2,
    createdAt: t0,
  });
  badBonusBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 70,
    updatedAt: t0,
  });
  await assertFails(badBonusBatch.commit());

  // Valid claim for tier 1 (+₹5)
  const validBatch = aliceDb.batch();
  const t1 = pastDate(3000);
  validBatch.set(aliceDb.collection("referralMilestones").doc(`${ALICE_UID}_1`), {
    userId: ALICE_UID,
    tier: 1,
    bonusAmount: 5,
    referralCountAtClaim: 2,
    createdAt: t1,
  });
  validBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 25,
    updatedAt: t1,
  });
  await assertSucceeds(validBatch.commit());

  // Duplicate claim for tier 1 MUST fail
  const dupBatch = aliceDb.batch();
  const t2 = pastDate(2000);
  dupBatch.set(aliceDb.collection("referralMilestones").doc(`${ALICE_UID}_1`), {
    userId: ALICE_UID,
    tier: 1,
    bonusAmount: 5,
    referralCountAtClaim: 2,
    createdAt: t2,
  });
  dupBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    wallet: 30,
    updatedAt: t2,
  });
  await assertFails(dupBatch.commit());

  // Cross-user isolation: Bob cannot read or list Alice's milestone claims
  await assertFails(bobDb.collection("referralMilestones").doc(`${ALICE_UID}_1`).get());
  await assertFails(bobDb.collection("referralMilestones").get());
  await assertSucceeds(aliceDb.collection("referralMilestones").where("userId", "==", ALICE_UID).get());
});

test("PRO VIP Pass: admin config bounds, wallet-buy blocked, UPI deposit & admin activation, double-buy guard", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceFF",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 60,
      winningBalance: 40,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobFF",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 20,
      winningBalance: 0,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
  });

  // Invalid VIP price (<19) rejected
  await assertFails(
    adminDb.collection("settings").doc("app").set({
      upiId: "owner@upi",
      upiName: "Firebattle",
      adminPhone: "9876543210",
      vipPassEnabled: true,
      vipPassPrice: 5,
      vipPassDays: 30,
      updatedAt: pastDate(5000),
    })
  );

  // Admin saves valid VIP config (₹49 / 30 days)
  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "owner@upi",
      upiName: "Firebattle",
      adminPhone: "9876543210",
      vipPassEnabled: true,
      vipPassPrice: 49,
      vipPassDays: 30,
      updatedAt: pastDate(5000),
    })
  );

  const buyTime = pastDate(3000);
  const expTime = new Date(buyTime.getTime() + 30 * 24 * 60 * 60 * 1000);

  // Player CANNOT self-purchase VIP pass using wallet balance anymore
  {
    const walletBuyBatch = aliceDb.batch();
    walletBuyBatch.set(aliceDb.collection("vipPasses").doc("vip_wallet_blocked"), {
      userId: ALICE_UID,
      ign: "AliceFF",
      pricePaid: 49,
      durationDays: 30,
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    walletBuyBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 11,
      winningBalance: 11,
      vipExpiresAt: expTime,
      vipPassCount: 1,
      vipTotalSpent: 49,
      lastVipPassId: "vip_wallet_blocked",
      updatedAt: buyTime,
    });
    await assertFails(walletBuyBatch.commit());
  }

  // Player CANNOT submit VIP_PASS UPI request with wrong amount (₹10 instead of ₹49)
  await assertFails(
    aliceDb.collection("deposits").doc("dep_vip_bad_amt").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 10,
      utr: "UPIVIP123456",
      purpose: "VIP_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );

  // Alice submits valid ₹49 VIP_PASS UPI payment request
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_vip_alice_1").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 49,
      utr: "UPIVIP998877",
      purpose: "VIP_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );

  // Admin CANNOT attach wallet bonusAmount (> 0) to a VIP_PASS deposit
  await assertFails(
    adminDb.collection("deposits").doc("dep_vip_alice_1").update({
      status: "Approved",
      bonusAmount: 5,
      updatedAt: buyTime,
    })
  );

  // Admin CANNOT alter wallet when activating VIP Pass
  {
    const badAdminWalletTouch = adminDb.batch();
    badAdminWalletTouch.update(adminDb.collection("deposits").doc("dep_vip_alice_1"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: buyTime,
    });
    badAdminWalletTouch.set(adminDb.collection("vipPasses").doc("vip_alice_bad_wallet"), {
      userId: ALICE_UID,
      ign: "AliceFF",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_vip_alice_1",
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    badAdminWalletTouch.update(adminDb.collection("users").doc(ALICE_UID), {
      wallet: 109,
      vipExpiresAt: expTime,
      vipPassCount: 1,
      vipTotalSpent: 49,
      lastVipPassId: "vip_alice_bad_wallet",
      updatedAt: buyTime,
    });
    await assertFails(badAdminWalletTouch.commit());
  }

  // Admin verifies UPI and atomically activates Alice's PRO VIP Pass (wallet stays 60, winningBalance stays 40)
  {
    const okAdminBatch = adminDb.batch();
    okAdminBatch.update(adminDb.collection("deposits").doc("dep_vip_alice_1"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: buyTime,
    });
    okAdminBatch.set(adminDb.collection("vipPasses").doc("vip_alice_1"), {
      userId: ALICE_UID,
      ign: "AliceFF",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_vip_alice_1",
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    okAdminBatch.update(adminDb.collection("users").doc(ALICE_UID), {
      vipExpiresAt: expTime,
      vipPassCount: 1,
      vipTotalSpent: 49,
      lastVipPassId: "vip_alice_1",
      updatedAt: buyTime,
    });
    await assertSucceeds(okAdminBatch.commit());
  }

  // Active VIP player CANNOT submit a second VIP_PASS UPI order while active
  await assertFails(
    aliceDb.collection("deposits").doc("dep_vip_alice_dup").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceFF",
      amount: 49,
      utr: "UPIVIP222222",
      purpose: "VIP_PASS",
      status: "Pending",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user privacy: Bob cannot read Alice's VIP pass receipt; Admin can list all
  await assertFails(bobDb.collection("vipPasses").doc("vip_alice_1").get());
  await assertFails(bobDb.collection("vipPasses").get());
  await assertSucceeds(aliceDb.collection("vipPasses").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("vipPasses").get());

  // Legacy settings (default vipPassPrice 49, vipPassDays 30) & +6h clock skew on expiresAt succeed while +48h spoof fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("settings").doc("app").set({
      upiId: "owner@upi",
      upiName: "Firebattle",
      adminPhone: "9876543210",
      updatedAt: pastDate(60000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobLegacy",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 306,
      winningBalance: 0,
      lastPassClaimId: `${BOB_UID}_FREE_4`,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
  });

  const skewBuyTime = pastDate(1000);
  await assertSucceeds(
    bobDb.collection("deposits").doc("dep_vip_bob_1").set({
      userId: BOB_UID,
      phone: "9876543211",
      ign: "BobLegacy",
      amount: 49,
      utr: "UPIBOB494949",
      purpose: "VIP_PASS",
      status: "Pending",
      createdAt: skewBuyTime,
      updatedAt: skewBuyTime,
    })
  );

  const badSpoofExp = new Date(skewBuyTime.getTime() + (30 * 24 + 48) * 60 * 60 * 1000);
  {
    const spoofBatch = adminDb.batch();
    spoofBatch.update(adminDb.collection("deposits").doc("dep_vip_bob_1"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: skewBuyTime,
    });
    spoofBatch.set(adminDb.collection("vipPasses").doc("vip_bob_spoof"), {
      userId: BOB_UID,
      ign: "BobLegacy",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_vip_bob_1",
      purchasedAt: skewBuyTime,
      expiresAt: badSpoofExp,
    });
    spoofBatch.update(adminDb.collection("users").doc(BOB_UID), {
      vipExpiresAt: badSpoofExp,
      vipPassCount: 1,
      vipTotalSpent: 49,
      lastVipPassId: "vip_bob_spoof",
      updatedAt: skewBuyTime,
    });
    await assertFails(spoofBatch.commit());
  }

  const skewedOkExp = new Date(skewBuyTime.getTime() + (30 * 24 + 6) * 60 * 60 * 1000);
  {
    const okLegacyBatch = adminDb.batch();
    okLegacyBatch.update(adminDb.collection("deposits").doc("dep_vip_bob_1"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: skewBuyTime,
    });
    okLegacyBatch.set(adminDb.collection("vipPasses").doc("vip_bob_legacy"), {
      userId: BOB_UID,
      ign: "BobLegacy",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_vip_bob_1",
      purchasedAt: skewBuyTime,
      expiresAt: skewedOkExp,
    });
    okLegacyBatch.update(adminDb.collection("users").doc(BOB_UID), {
      vipExpiresAt: skewedOkExp,
      vipPassCount: 1,
      vipTotalSpent: 49,
      lastVipPassId: "vip_bob_legacy",
      updatedAt: skewBuyTime,
    });
    await assertSucceeds(okLegacyBatch.commit());
  }
});

test("VIP Perks: 50% Withdrawal Fee Discount & 2X Daily Mystery Scratch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const futureVip = new Date(Date.now() + 15 * 24 * 60 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("settings").doc("app").set({
      upiId: "owner@upi",
      upiName: "Firebattle",
      adminPhone: "9876543210",
      withdrawalFeePercent: 10,
      minWithdrawal: 50,
      updatedAt: pastDate(60000),
    });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceVIP",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 200,
      winningBalance: 200,
      vipExpiresAt: futureVip,
      vipPassCount: 1,
      vipTotalSpent: 49,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobReg",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 200,
      winningBalance: 200,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });

  // VIP Alice pays 5% fee on ₹100 withdrawal = ₹5 fee, ₹95 net (10% / 2 = 5%)
  {
    const t = pastDate(10000);
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("withdrawals").doc("wd_alice_vip"), {
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceVIP",
      amount: 100,
      feeAmount: 5,
      netPayout: 95,
      upiId: "alice@upi",
      status: "Pending",
      createdAt: t,
      updatedAt: t,
    });
    batch.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 100,
      winningBalance: 100,
      updatedAt: t,
    });
    await assertSucceeds(batch.commit());
  }

  // Non-VIP Bob trying to claim 5% fee MUST fail (must pay full 10% = ₹10 fee)
  {
    const t = pastDate(10000);
    const badBobWd = bobDb.batch();
    badBobWd.set(bobDb.collection("withdrawals").doc("wd_bob_bad"), {
      userId: BOB_UID,
      phone: "9876543211",
      ign: "BobReg",
      amount: 100,
      feeAmount: 5,
      netPayout: 95,
      upiId: "bob@upi",
      status: "Pending",
      createdAt: t,
      updatedAt: t,
    });
    badBobWd.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 100,
      winningBalance: 100,
      updatedAt: t,
    });
    await assertFails(badBobWd.commit());
  }

  // VIP Alice can scratch TWICE within 24h window, 3rd scratch blocked
  const s1 = pastDate(20000);
  {
    const b1 = aliceDb.batch();
    b1.set(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      userId: ALICE_UID,
      streakCount: 0,
      totalCheckIns: 0,
      totalStreakEarnings: 0,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      scratchDayStartAt: s1,
      scratchesToday: 1,
      totalScratches: 1,
      totalScratchEarnings: 4,
      lastClaimType: "SCRATCH_FREE",
      lastClaimAmount: 4,
      lastClaimAt: s1,
      totalClaimCount: 1,
    });
    b1.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 104,
      updatedAt: s1,
    });
    await assertSucceeds(b1.commit());
  }

  const s2 = pastDate(10000);
  {
    const b2 = aliceDb.batch();
    b2.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      scratchDayStartAt: s1,
      scratchesToday: 2,
      totalScratches: 2,
      totalScratchEarnings: 10,
      lastClaimType: "SCRATCH_FREE",
      lastClaimAmount: 6,
      lastClaimAt: s2,
      totalClaimCount: 2,
    });
    b2.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 110,
      updatedAt: s2,
    });
    await assertSucceeds(b2.commit());
  }

  // 3rd scratch inside same 24h MUST fail even for VIP
  const s3 = pastDate(2000);
  {
    const b3 = aliceDb.batch();
    b3.update(aliceDb.collection("dailyBonusStates").doc(ALICE_UID), {
      scratchDayStartAt: s1,
      scratchesToday: 3,
      totalScratches: 3,
      totalScratchEarnings: 15,
      lastClaimType: "SCRATCH_FREE",
      lastClaimAmount: 5,
      lastClaimAt: s3,
      totalClaimCount: 3,
    });
    b3.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 115,
      updatedAt: s3,
    });
    await assertFails(b3.commit());
  }
});

test("Booyah Pass: computes verified XP, unlocks Free & PRO tiers, and blocks cheats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const futureVip = new Date(Date.now() + 20 * 24 * 60 * 60 * 1000);

  // Alice has VIP + 1 referral (40 XP) + 2 bonus claims (20 XP) + 2 ads watched (30 XP) = 90 XP (>= Tier 1 30 XP & Tier 2 80 XP)
  // Bob has NO VIP + 0 referrals + 2 bonus claims (20 XP) + 1 ad (15 XP) = 35 XP (>= Tier 1 30 XP only)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceVIP",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 50,
      winningBalance: 0,
      referralCount: 1,
      vipExpiresAt: futureVip,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
    await db.collection("dailyBonusStates").doc(ALICE_UID).set({
      userId: ALICE_UID,
      streakCount: 2,
      lastCheckInAt: pastDate(20000),
      totalCheckIns: 2,
      totalStreakEarnings: 3,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 2,
      lastClaimAt: pastDate(20000),
      totalClaimCount: 2,
    });
    await db.collection("adRewardStates").doc(ALICE_UID).set({
      userId: ALICE_UID,
      dayStartAt: pastDate(20000),
      adsWatchedToday: 2,
      totalAdsWatched: 2,
      totalAdEarnings: 2,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(20000),
    });

    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobReg",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 10,
      winningBalance: 0,
      referralCount: 0,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
    await db.collection("dailyBonusStates").doc(BOB_UID).set({
      userId: BOB_UID,
      streakCount: 2,
      lastCheckInAt: pastDate(20000),
      totalCheckIns: 2,
      totalStreakEarnings: 3,
      freeSpinsToday: 0,
      adSpinsToday: 0,
      totalSpins: 0,
      totalSpinEarnings: 0,
      lastClaimType: "CHECKIN",
      lastClaimAmount: 2,
      lastClaimAt: pastDate(20000),
      totalClaimCount: 2,
    });
    await db.collection("adRewardStates").doc(BOB_UID).set({
      userId: BOB_UID,
      dayStartAt: pastDate(20000),
      adsWatchedToday: 1,
      totalAdsWatched: 1,
      totalAdEarnings: 1,
      lastRewardAmount: 1,
      lastAdRewardAt: pastDate(20000),
    });
  });

  const t1 = pastDate(5000);

  // Non-VIP Bob CANNOT claim PRO Tier 1
  {
    const bobPro = bobDb.batch();
    bobPro.set(bobDb.collection("passClaims").doc(`${BOB_UID}_PRO_1`), {
      userId: BOB_UID,
      track: "PRO",
      tier: 1,
      bonusAmount: 4,
      xpAtClaim: 35,
      createdAt: t1,
    });
    bobPro.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 14,
      lastPassClaimId: `${BOB_UID}_PRO_1`,
      updatedAt: t1,
    });
    await assertFails(bobPro.commit());
  }

  // Non-VIP Bob CAN claim FREE Tier 1 (+₹1)
  {
    const bobFree = bobDb.batch();
    bobFree.set(bobDb.collection("passClaims").doc(`${BOB_UID}_FREE_1`), {
      userId: BOB_UID,
      track: "FREE",
      tier: 1,
      bonusAmount: 1,
      xpAtClaim: 35,
      createdAt: t1,
    });
    bobFree.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 11,
      lastPassClaimId: `${BOB_UID}_FREE_1`,
      updatedAt: t1,
    });
    await assertSucceeds(bobFree.commit());
  }

  // VIP Alice (90 XP) CANNOT claim Tier 3 (requires 150 XP)
  {
    const tooHigh = aliceDb.batch();
    tooHigh.set(aliceDb.collection("passClaims").doc(`${ALICE_UID}_PRO_3`), {
      userId: ALICE_UID,
      track: "PRO",
      tier: 3,
      bonusAmount: 8,
      xpAtClaim: 90,
      createdAt: t1,
    });
    tooHigh.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 58,
      lastPassClaimId: `${ALICE_UID}_PRO_3`,
      updatedAt: t1,
    });
    await assertFails(tooHigh.commit());
  }

  // VIP Alice (90 XP) CAN claim PRO Tier 2 (+₹6, wallet 50 -> 56)
  {
    const okPro = aliceDb.batch();
    okPro.set(aliceDb.collection("passClaims").doc(`${ALICE_UID}_PRO_2`), {
      userId: ALICE_UID,
      track: "PRO",
      tier: 2,
      bonusAmount: 6,
      xpAtClaim: 90,
      createdAt: t1,
    });
    okPro.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 56,
      lastPassClaimId: `${ALICE_UID}_PRO_2`,
      updatedAt: t1,
    });
    await assertSucceeds(okPro.commit());
  }

  // Duplicate claim MUST fail
  {
    const dup = aliceDb.batch();
    dup.set(aliceDb.collection("passClaims").doc(`${ALICE_UID}_PRO_2`), {
      userId: ALICE_UID,
      track: "PRO",
      tier: 2,
      bonusAmount: 6,
      xpAtClaim: 90,
      createdAt: pastDate(2000),
    });
    dup.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 62,
      lastPassClaimId: `${ALICE_UID}_PRO_2`,
      updatedAt: pastDate(2000),
    });
    await assertFails(dup.commit());
  }
});

test("2X Refer Pass: admin config bounds, wallet-buy blocked, UPI deposit & admin activation, double-buy block & 2X referrer bonus", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();

  // Admin can configure 2X Refer Pass settings within bounds (19..499, 7..90)
  await assertSucceeds(adminDb.collection("settings").doc("app").set({
    upiId: "owner@upi",
    upiName: "Firebattle",
    adminPhone: "9876543210",
    referralBonus: 15,
    referPassEnabled: true,
    referPassPrice: 29,
    referPassDays: 30,
    updatedAt: pastDate(10000),
  }));

  // Invalid price (< 19 or > 499) and invalid days (< 7) MUST fail
  await assertFails(adminDb.collection("settings").doc("app").update({
    referPassPrice: 10,
    updatedAt: pastDate(5000),
  }));
  await assertFails(adminDb.collection("settings").doc("app").update({
    referPassPrice: 500,
    updatedAt: pastDate(5000),
  }));
  await assertFails(adminDb.collection("settings").doc("app").update({
    referPassDays: 3,
    updatedAt: pastDate(5000),
  }));

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      ign: "AliceRefer",
      gameUid: "111222",
      phone: "9876543210",
      wallet: 100,
      winningBalance: 85,
      referralCode: "FBALICE2X",
      referralCount: 0,
      referralEarnings: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
    await db.collection("referralCodes").doc("FBALICE2X").set({
      code: "FBALICE2X",
      userId: ALICE_UID,
      ign: "AliceRefer",
      createdAt: pastDate(60000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      ign: "BobJoiner",
      gameUid: "333444",
      phone: "9876543211",
      wallet: 10,
      winningBalance: 0,
      referralCode: "FBBOB1X",
      referralCount: 0,
      referralEarnings: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
    await db.collection("referralCodes").doc("FBBOB1X").set({
      code: "FBBOB1X",
      userId: BOB_UID,
      ign: "BobJoiner",
      createdAt: pastDate(60000),
    });
    await db.collection("users").doc("charlie_uid").set({
      userId: "charlie_uid",
      email: "charlie@example.com",
      ign: "CharlieNew",
      gameUid: "555666",
      phone: "9876543212",
      wallet: 0,
      winningBalance: 0,
      referralCount: 0,
      referralEarnings: 0,
      createdAt: pastDate(60000),
      updatedAt: pastDate(60000),
    });
  });

  // Without 2X Refer Pass, Bob cannot receive 2X referrer bonus (30) when Charlie applies Bob's code
  {
    const t = pastDate(5000);
    const cheat = charlieDb.batch();
    cheat.set(charlieDb.collection("referrals").doc("charlie_uid"), {
      referredUid: "charlie_uid",
      referredIgn: "CharlieNew",
      referrerUid: BOB_UID,
      referrerCode: "FBBOB1X",
      bonusAmount: 15,
      referrerBonus: 30,
      createdAt: t,
    });
    cheat.update(charlieDb.collection("users").doc(BOB_UID), {
      wallet: 40,
      referralCount: 1,
      referralEarnings: 30,
      updatedAt: t,
    });
    cheat.update(charlieDb.collection("users").doc("charlie_uid"), {
      wallet: 15,
      referredByUid: BOB_UID,
      referredByCode: "FBBOB1X",
      updatedAt: t,
    });
    await assertFails(cheat.commit());
  }

  const buyTime = pastDate(2000);
  const expTime = new Date(buyTime.getTime() + 30 * 24 * 60 * 60 * 1000);

  // Player CANNOT buy 2X Refer Pass using wallet balance
  {
    const walletBuy = aliceDb.batch();
    walletBuy.set(aliceDb.collection("referPasses").doc("refer_wallet_blocked"), {
      userId: ALICE_UID,
      ign: "AliceRefer",
      pricePaid: 29,
      durationDays: 30,
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    walletBuy.update(aliceDb.collection("users").doc(ALICE_UID), {
      wallet: 71,
      winningBalance: 71,
      referPassExpiresAt: expTime,
      referPassCount: 1,
      referPassTotalSpent: 29,
      lastReferPassId: "refer_wallet_blocked",
      updatedAt: buyTime,
    });
    await assertFails(walletBuy.commit());
  }

  // Player CANNOT submit REFER_PASS UPI request with wrong price (₹5 instead of ₹29)
  await assertFails(
    aliceDb.collection("deposits").doc("dep_ref_bad_amt").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceRefer",
      amount: 5,
      utr: "UPIREF112233",
      purpose: "REFER_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );

  // Alice submits valid ₹29 REFER_PASS UPI payment request
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_ref_alice_1").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceRefer",
      amount: 29,
      utr: "UPIREF292929",
      purpose: "REFER_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );

  // Admin verifies UPI and atomically activates 2X Refer Pass for Alice (wallet remains 100!)
  {
    const adminActivate = adminDb.batch();
    adminActivate.update(adminDb.collection("deposits").doc("dep_ref_alice_1"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: buyTime,
    });
    adminActivate.set(adminDb.collection("referPasses").doc("refer_alice_1"), {
      userId: ALICE_UID,
      ign: "AliceRefer",
      pricePaid: 29,
      durationDays: 30,
      depositId: "dep_ref_alice_1",
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    adminActivate.update(adminDb.collection("users").doc(ALICE_UID), {
      referPassExpiresAt: expTime,
      referPassCount: 1,
      referPassTotalSpent: 29,
      lastReferPassId: "refer_alice_1",
      updatedAt: buyTime,
    });
    await assertSucceeds(adminActivate.commit());
  }

  // Cross-user privacy: Bob cannot read Alice's refer pass; Admin can list all
  await assertFails(bobDb.collection("referPasses").doc("refer_alice_1").get());
  await assertFails(bobDb.collection("referPasses").get());
  await assertSucceeds(aliceDb.collection("referPasses").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("referPasses").get());

  // Double-buy while 2X Refer Pass is active MUST fail (both UPI order & Admin activation)
  await assertFails(
    aliceDb.collection("deposits").doc("dep_ref_alice_dup").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "AliceRefer",
      amount: 29,
      utr: "UPIREF999999",
      purpose: "REFER_PASS",
      status: "Pending",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Bob applies active 2X Refer Pass Alice's code: Bob gets 1X (15) and Alice MUST get 2X (30)
  // Note: Alice's wallet is still 100 -> 100 + 30 = 130!
  {
    const t = pastDate(1000);
    const batch1x = bobDb.batch();
    batch1x.set(bobDb.collection("referrals").doc(BOB_UID), {
      referredUid: BOB_UID,
      referredIgn: "BobJoiner",
      referrerUid: ALICE_UID,
      referrerCode: "FBALICE2X",
      bonusAmount: 15,
      referrerBonus: 15,
      createdAt: t,
    });
    batch1x.update(bobDb.collection("users").doc(ALICE_UID), {
      wallet: 115,
      referralCount: 1,
      referralEarnings: 15,
      updatedAt: t,
    });
    batch1x.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 25,
      referredByUid: ALICE_UID,
      referredByCode: "FBALICE2X",
      updatedAt: t,
    });
    await assertFails(batch1x.commit());

    const batch2x = bobDb.batch();
    batch2x.set(bobDb.collection("referrals").doc(BOB_UID), {
      referredUid: BOB_UID,
      referredIgn: "BobJoiner",
      referrerUid: ALICE_UID,
      referrerCode: "FBALICE2X",
      bonusAmount: 15,
      referrerBonus: 30,
      createdAt: t,
    });
    batch2x.update(bobDb.collection("users").doc(ALICE_UID), {
      wallet: 130,
      referralCount: 1,
      referralEarnings: 30,
      updatedAt: t,
    });
    batch2x.update(bobDb.collection("users").doc(BOB_UID), {
      wallet: 25,
      referredByUid: ALICE_UID,
      referredByCode: "FBALICE2X",
      updatedAt: t,
    });
    await assertSucceeds(batch2x.commit());
  }

  // Expired 2X Refer Pass Bob gets 1X only (15) when Charlie applies Bob's code
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).update({
      referPassExpiresAt: pastDate(60000),
    });
  });
  {
    const t = pastDate(1000);
    const batch1xBob = charlieDb.batch();
    batch1xBob.set(charlieDb.collection("referrals").doc("charlie_uid"), {
      referredUid: "charlie_uid",
      referredIgn: "CharlieNew",
      referrerUid: BOB_UID,
      referrerCode: "FBBOB1X",
      bonusAmount: 15,
      referrerBonus: 15,
      createdAt: t,
    });
    batch1xBob.update(charlieDb.collection("users").doc(BOB_UID), {
      wallet: 40,
      referralCount: 1,
      referralEarnings: 15,
      updatedAt: t,
    });
    batch1xBob.update(charlieDb.collection("users").doc("charlie_uid"), {
      wallet: 15,
      referredByUid: BOB_UID,
      referredByCode: "FBBOB1X",
      updatedAt: t,
    });
    await assertSucceeds(batch1xBob.commit());
  }
});

test("ServerClock probe isolation and ₹49 2X Refer Pass admin approval", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  // Admin can write own serverClocks/{adminUid}, cannot write/read Alice's
  await assertSucceeds(adminDb.collection("serverClocks").doc(ADMIN_UID).set({ ts: pastDate(500) }));
  await assertFails(adminDb.collection("serverClocks").doc(ALICE_UID).set({ ts: pastDate(500) }));
  await assertFails(bobDb.collection("serverClocks").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("serverClocks").get());

  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "9876543210",
      referralBonus: 10,
      referPassEnabled: true,
      referPassPrice: 49,
      referPassDays: 30,
      updatedAt: pastDate(10000),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      ign: "Alice49",
      gameUid: "49494949",
      phone: "9876543210",
      wallet: 0,
      winningBalance: 0,
      referralCode: "FBALIC49",
      referredByUid: "",
      referredByCode: "",
      referralCount: 0,
      referralEarnings: 0,
      referPassCount: 0,
      referPassTotalSpent: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const buyTime = pastDate(1500);
  const expTime = new Date(buyTime.getTime() + 30 * 24 * 60 * 60 * 1000);

  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_ref_49").set({
      userId: ALICE_UID,
      phone: "9876543210",
      ign: "Alice49",
      amount: 49,
      utr: "UPIREF494949",
      purpose: "REFER_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );

  const approve49 = adminDb.batch();
  approve49.update(adminDb.collection("deposits").doc("dep_ref_49"), {
    status: "Approved",
    bonusAmount: 0,
    updatedAt: buyTime,
  });
  approve49.set(adminDb.collection("referPasses").doc("refer_alice_49"), {
    userId: ALICE_UID,
    ign: "Alice49",
    pricePaid: 49,
    durationDays: 30,
    depositId: "dep_ref_49",
    purchasedAt: buyTime,
    expiresAt: expTime,
  });
  approve49.update(adminDb.collection("users").doc(ALICE_UID), {
    referPassExpiresAt: expTime,
    referPassCount: 1,
    referPassTotalSpent: 49,
    lastReferPassId: "refer_alice_49",
    updatedAt: buyTime,
  });
  await assertSucceeds(approve49.commit());
});

test("Admin approves ₹49 2X Refer Pass & VIP Pass for full player profile and admin own account without exceeding expression limit", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();

  await assertSucceeds(
    adminDb.collection("settings").doc("app").set({
      upiId: "firebattle@upi",
      upiName: "Firebattle Esports",
      adminPhone: "8320536769",
      referralBonus: 10,
      vipPassEnabled: true,
      vipPassPrice: 49,
      vipPassDays: 30,
      referPassEnabled: true,
      referPassPrice: 49,
      referPassDays: 30,
      updatedAt: pastDate(10000),
    })
  );

  const seedFullUser = async (db, uid, ign, email) => {
    await db.collection("users").doc(uid).set({
      userId: uid,
      email,
      ign,
      gameUid: "123456789",
      phone: "8320536769",
      wallet: 250,
      winningBalance: 100,
      referralCode: "FBPLAYER9",
      referredByUid: "someone_else_uid",
      referredByCode: "FBFRIEND1",
      referralCount: 3,
      referralEarnings: 30,
      lastLudoRoomId: "room_history_1",
      vipExpiresAt: pastDate(86400000),
      vipPassCount: 1,
      vipTotalSpent: 49,
      lastVipPassId: "vip_expired_1",
      lastPassClaimId: `${uid}_FREE_1`,
      referPassCount: 0,
      referPassTotalSpent: 0,
      createdAt: pastDate(100000),
      updatedAt: pastDate(100000),
    });
  };

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedFullUser(db, ALICE_UID, "AliceFull", "alice@test.com");
    await seedFullUser(db, ADMIN_UID, "Chauhan Jignesh", ADMIN_EMAIL);
  });

  const buyTime = pastDate(1500);
  const expTime = new Date(buyTime.getTime() + 30 * 24 * 60 * 60 * 1000);

  // 1. Full player submits & Admin approves ₹49 REFER_PASS
  await assertSucceeds(
    aliceDb.collection("deposits").doc("dep_full_ref_49").set({
      userId: ALICE_UID,
      phone: "8320536769",
      ign: "AliceFull",
      amount: 49,
      utr: "FBXPVGAXV521",
      purpose: "REFER_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );
  {
    const batch = adminDb.batch();
    batch.update(adminDb.collection("deposits").doc("dep_full_ref_49"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: buyTime,
    });
    batch.set(adminDb.collection("referPasses").doc("refer_full_49"), {
      userId: ALICE_UID,
      ign: "AliceFull",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_full_ref_49",
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    batch.update(adminDb.collection("users").doc(ALICE_UID), {
      referPassExpiresAt: expTime,
      referPassCount: 1,
      referPassTotalSpent: 49,
      lastReferPassId: "refer_full_49",
      updatedAt: buyTime,
    });
    await assertSucceeds(batch.commit());
  }

  // 2. Admin buys & approves ₹49 REFER_PASS + VIP_PASS on Admin's own full profile
  await assertSucceeds(
    adminDb.collection("deposits").doc("dep_admin_self_ref_49").set({
      userId: ADMIN_UID,
      phone: "8320536769",
      ign: "Chauhan Jignesh",
      amount: 49,
      utr: "FBXPVGAXV999",
      purpose: "REFER_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );
  {
    const selfRefBatch = adminDb.batch();
    selfRefBatch.update(adminDb.collection("deposits").doc("dep_admin_self_ref_49"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: buyTime,
    });
    selfRefBatch.set(adminDb.collection("referPasses").doc("refer_admin_self_49"), {
      userId: ADMIN_UID,
      ign: "Chauhan Jignesh",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_admin_self_ref_49",
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    selfRefBatch.update(adminDb.collection("users").doc(ADMIN_UID), {
      referPassExpiresAt: expTime,
      referPassCount: 1,
      referPassTotalSpent: 49,
      lastReferPassId: "refer_admin_self_49",
      updatedAt: buyTime,
    });
    await assertSucceeds(selfRefBatch.commit());
  }

  await assertSucceeds(
    adminDb.collection("deposits").doc("dep_admin_self_vip_49").set({
      userId: ADMIN_UID,
      phone: "8320536769",
      ign: "Chauhan Jignesh",
      amount: 49,
      utr: "FBXVIPADMIN49",
      purpose: "VIP_PASS",
      status: "Pending",
      createdAt: buyTime,
      updatedAt: buyTime,
    })
  );
  {
    const selfVipBatch = adminDb.batch();
    selfVipBatch.update(adminDb.collection("deposits").doc("dep_admin_self_vip_49"), {
      status: "Approved",
      bonusAmount: 0,
      updatedAt: buyTime,
    });
    selfVipBatch.set(adminDb.collection("vipPasses").doc("vip_admin_self_49"), {
      userId: ADMIN_UID,
      ign: "Chauhan Jignesh",
      pricePaid: 49,
      durationDays: 30,
      depositId: "dep_admin_self_vip_49",
      purchasedAt: buyTime,
      expiresAt: expTime,
    });
    selfVipBatch.update(adminDb.collection("users").doc(ADMIN_UID), {
      vipExpiresAt: expTime,
      vipPassCount: 2,
      vipTotalSpent: 98,
      lastVipPassId: "vip_admin_self_49",
      updatedAt: buyTime,
    });
    await assertSucceeds(selfVipBatch.commit());
  }
});

test("Diamond & Redeem Code Store: admin pack CRUD, player active-only query, snapshot-locked orders, isolation, and atomic fulfillment", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  const t1 = pastDate(10000);
  const t2 = pastDate(8000);
  const t3 = pastDate(6000);
  const t4 = pastDate(4000);
  const t5 = pastDate(2000);
  const futureTime = new Date(Date.now() + 60 * 60 * 1000);

  // Player CANNOT create store packs
  await assertFails(
    aliceDb.collection("storeItems").doc("pack_hack").set({
      title: "100 Diamonds",
      category: "DIAMOND",
      gameOrPlatform: "Free Fire MAX",
      price: 10,
      badge: "HOT",
      deliveryNote: "5-15 mins",
      active: true,
      soldCount: 0,
      createdBy: ALICE_UID,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Admin CANNOT create store pack with soldCount != 0
  await assertFails(
    adminDb.collection("storeItems").doc("pack_bad_sold").set({
      title: "100 Diamonds",
      category: "DIAMOND",
      gameOrPlatform: "Free Fire MAX",
      price: 85,
      badge: "HOT",
      deliveryNote: "5-15 mins",
      active: true,
      soldCount: 5,
      createdBy: ADMIN_UID,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Admin CANNOT create store pack with ghost field
  await assertFails(
    adminDb.collection("storeItems").doc("pack_ghost").set({
      title: "100 Diamonds",
      category: "DIAMOND",
      gameOrPlatform: "Free Fire MAX",
      price: 85,
      active: true,
      soldCount: 0,
      wholesaleCost: 70,
      createdBy: ADMIN_UID,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Admin creates an active pack and an inactive pack
  await assertSucceeds(
    adminDb.collection("storeItems").doc("ff_100_dia").set({
      title: "100 Diamonds",
      category: "DIAMOND",
      gameOrPlatform: "Free Fire MAX",
      price: 85,
      badge: "HOT",
      deliveryNote: "5-15 min UID Top-Up",
      active: true,
      soldCount: 0,
      createdBy: ADMIN_UID,
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    adminDb.collection("storeItems").doc("paused_pack").set({
      title: "520 Diamonds",
      category: "DIAMOND",
      gameOrPlatform: "Free Fire MAX",
      price: 420,
      badge: "",
      deliveryNote: "Paused",
      active: false,
      soldCount: 0,
      createdBy: ADMIN_UID,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Player active-only query succeeds; unfiltered list fails
  await assertSucceeds(aliceDb.collection("storeItems").where("active", "==", true).get());
  await assertFails(aliceDb.collection("storeItems").get());
  // Admin can list all packs
  await assertSucceeds(adminDb.collection("storeItems").get());

  // Admin can toggle active status
  await assertSucceeds(
    adminDb.collection("storeItems").doc("paused_pack").update({
      active: false,
      deliveryNote: "Temporarily out of stock",
      updatedAt: t2,
    })
  );

  // Player order fails on inactive pack
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_inactive").set({
      itemId: "paused_pack",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "520 Diamonds",
      category: "DIAMOND",
      price: 420,
      targetInfo: "123456789",
      utr: "123456789012",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Player order fails if price tampered
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_tampered_price").set({
      itemId: "ff_100_dia",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 10,
      targetInfo: "123456789",
      utr: "123456789012",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Player order fails if invalid UTR
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_bad_utr").set({
      itemId: "ff_100_dia",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 85,
      targetInfo: "123456789",
      utr: "SHORT",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Player order fails if non-empty deliveryCode on create
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_fake_code").set({
      itemId: "ff_100_dia",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 85,
      targetInfo: "123456789",
      utr: "123456789012",
      status: "Pending",
      deliveryCode: "FAKE-CODE-1234",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Player order fails with ghost field or future timestamp
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_future").set({
      itemId: "ff_100_dia",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 85,
      targetInfo: "123456789",
      utr: "123456789012",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      createdAt: futureTime,
      updatedAt: futureTime,
    })
  );
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_ghost").set({
      itemId: "ff_100_dia",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 85,
      targetInfo: "123456789",
      utr: "123456789012",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      extraFlag: true,
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Valid player order succeeds
  await assertSucceeds(
    aliceDb.collection("storeOrders").doc("ord_alice_1").set({
      itemId: "ff_100_dia",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 85,
      targetInfo: "123456789",
      utr: "435678901234",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Cross-user isolation & owner queries
  await assertSucceeds(aliceDb.collection("storeOrders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("storeOrders").get());
  await assertFails(bobDb.collection("storeOrders").doc("ord_alice_1").get());
  await assertFails(bobDb.collection("storeOrders").where("userId", "==", ALICE_UID).get());
  await assertFails(
    aliceDb.collection("storeOrders").doc("ord_alice_1").update({
      status: "Delivered",
      deliveryCode: "SELF-HACK",
      updatedAt: t3,
    })
  );

  // Admin atomically marks Delivered and increments soldCount
  const fulfillBatch = adminDb.batch();
  fulfillBatch.update(adminDb.collection("storeOrders").doc("ord_alice_1"), {
    status: "Delivered",
    deliveryCode: "UID-123456789-SENT",
    adminNote: "Top-up done!",
    updatedAt: t3,
  });
  fulfillBatch.update(adminDb.collection("storeItems").doc("ff_100_dia"), {
    soldCount: 1,
    updatedAt: t3,
  });
  await assertSucceeds(fulfillBatch.commit());

  // Re-editing already Delivered order (double fulfill) MUST fail
  await assertFails(
    adminDb.collection("storeOrders").doc("ord_alice_1").update({
      status: "Rejected",
      adminNote: "Cannot reverse",
      updatedAt: t4,
    })
  );

  // Admin can reject another pending order
  await assertSucceeds(
    bobDb.collection("storeOrders").doc("ord_bob_2").set({
      itemId: "ff_100_dia",
      userId: BOB_UID,
      ign: "BobFF",
      phone: "9876500002",
      itemTitle: "100 Diamonds",
      category: "DIAMOND",
      price: 85,
      targetInfo: "987654321",
      utr: "998877665544",
      status: "Pending",
      deliveryCode: "",
      adminNote: "",
      createdAt: t4,
      updatedAt: t4,
    })
  );
  await assertSucceeds(
    adminDb.collection("storeOrders").doc("ord_bob_2").update({
      status: "Rejected",
      adminNote: "UPI UTR not received",
      updatedAt: t5,
    })
  );

  // Admin can delete a paused store pack
  await assertSucceeds(adminDb.collection("storeItems").doc("paused_pack").delete());
});

test("Pro Headshot Guides: locked secrets denied before purchase, unlocked only after admin approval & entitlement", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();

  const t1 = pastDate(10000);
  const t2 = pastDate(8000);
  const t3 = pastDate(6000);
  const t4 = pastDate(4000);
  const t5 = pastDate(2000);

  // Admin creates public preview + locked secret atomically
  const seedBatch = adminDb.batch();
  seedBatch.set(adminDb.collection("proGuides").doc("sens_low_end"), {
    title: "2GB-4GB RAM Headshot Pack",
    deviceCategory: "LOW_END",
    price: 19,
    badge: "HOT",
    shortPreview: "Smooth drag sensitivity for budget phones.",
    active: true,
    soldCount: 0,
    createdBy: ADMIN_UID,
    createdAt: t1,
    updatedAt: t1,
  });
  seedBatch.set(adminDb.collection("proGuideSecrets").doc("sens_low_end"), {
    guideId: "sens_low_end",
    generalSens: 198,
    redDot: 190,
    scope2x: 178,
    scope4x: 165,
    sniperScope: 92,
    freeLook: 135,
    dpiText: "550 DPI",
    fireButtonSize: "44% size",
    hudType: "2-Finger Fast Drag",
    tips: "Use short J-curve drag for M1887.",
    updatedAt: t1,
  });
  await assertSucceeds(seedBatch.commit());

  // Unpaid players can query active previews, CANNOT list all previews, CANNOT read or list secrets
  await assertSucceeds(aliceDb.collection("proGuides").where("active", "==", true).get());
  await assertFails(aliceDb.collection("proGuides").get());
  await assertFails(aliceDb.collection("proGuideSecrets").doc("sens_low_end").get());
  await assertFails(bobDb.collection("proGuideSecrets").doc("sens_low_end").get());
  await assertFails(aliceDb.collection("proGuideSecrets").get());
  // Admin can read secret
  await assertSucceeds(adminDb.collection("proGuideSecrets").doc("sens_low_end").get());

  // Players CANNOT self-create entitlement or order with tampered price/status
  await assertFails(
    aliceDb.collection("proGuideEntitlements").doc(`${ALICE_UID}_sens_low_end`).set({
      userId: ALICE_UID,
      guideId: "sens_low_end",
      orderId: "fake_ord",
      pricePaid: 19,
      unlockedAt: t2,
    })
  );
  await assertFails(
    aliceDb.collection("proGuideOrders").doc("ord_bad_price").set({
      guideId: "sens_low_end",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      guideTitle: "2GB-4GB RAM Headshot Pack",
      deviceCategory: "LOW_END",
      price: 5,
      utr: "FB1234567890",
      status: "Pending",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );
  await assertFails(
    aliceDb.collection("proGuideOrders").doc("ord_bad_status").set({
      guideId: "sens_low_end",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      guideTitle: "2GB-4GB RAM Headshot Pack",
      deviceCategory: "LOW_END",
      price: 19,
      utr: "FB1234567890",
      status: "Approved",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Alice submits valid 1-tap auto UPI order
  await assertSucceeds(
    aliceDb.collection("proGuideOrders").doc("ord_guide_alice").set({
      guideId: "sens_low_end",
      userId: ALICE_UID,
      ign: "AliceFF",
      phone: "9876500001",
      guideTitle: "2GB-4GB RAM Headshot Pack",
      deviceCategory: "LOW_END",
      price: 19,
      utr: "FBX9K2L3M456",
      status: "Pending",
      adminNote: "",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Still locked while Pending + cross-user isolation
  await assertFails(aliceDb.collection("proGuideSecrets").doc("sens_low_end").get());
  await assertFails(bobDb.collection("proGuideOrders").doc("ord_guide_alice").get());
  await assertSucceeds(aliceDb.collection("proGuideOrders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("proGuideOrders").get());

  // Admin approves order atomically -> creates entitlement & increments soldCount
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("proGuideOrders").doc("ord_guide_alice"), {
    status: "Approved",
    adminNote: "Unlocked!",
    updatedAt: t3,
  });
  approveBatch.set(adminDb.collection("proGuideEntitlements").doc(`${ALICE_UID}_sens_low_end`), {
    userId: ALICE_UID,
    guideId: "sens_low_end",
    orderId: "ord_guide_alice",
    pricePaid: 19,
    unlockedAt: t3,
  });
  approveBatch.update(adminDb.collection("proGuides").doc("sens_low_end"), {
    soldCount: 1,
    updatedAt: t3,
  });
  await assertSucceeds(approveBatch.commit());

  // NOW Alice can read the secret sensitivity/HUD content & her entitlement, while Bob STILL cannot!
  await assertSucceeds(aliceDb.collection("proGuideSecrets").doc("sens_low_end").get());
  await assertSucceeds(aliceDb.collection("proGuideEntitlements").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("proGuideSecrets").doc("sens_low_end").get());
  await assertFails(bobDb.collection("proGuideEntitlements").doc(`${ALICE_UID}_sens_low_end`).get());

  // Cannot mutate Approved order again
  await assertFails(
    adminDb.collection("proGuideOrders").doc("ord_guide_alice").update({
      status: "Rejected",
      adminNote: "Nope",
      updatedAt: t4,
    })
  );

  // Admin can reject another pending order and delete a guide + secret
  await assertSucceeds(
    bobDb.collection("proGuideOrders").doc("ord_guide_bob").set({
      guideId: "sens_low_end",
      userId: BOB_UID,
      ign: "BobFF",
      phone: "9876500002",
      guideTitle: "2GB-4GB RAM Headshot Pack",
      deviceCategory: "LOW_END",
      price: 19,
      utr: "FBZ8A7B6C543",
      status: "Pending",
      adminNote: "",
      createdAt: t4,
      updatedAt: t4,
    })
  );
  await assertSucceeds(
    adminDb.collection("proGuideOrders").doc("ord_guide_bob").update({
      status: "Rejected",
      adminNote: "UPI not received",
      updatedAt: t5,
    })
  );
  const delBatch = adminDb.batch();
  delBatch.delete(adminDb.collection("proGuides").doc("sens_low_end"));
  delBatch.delete(adminDb.collection("proGuideSecrets").doc("sens_low_end"));
  await assertSucceeds(delBatch.commit());
});


