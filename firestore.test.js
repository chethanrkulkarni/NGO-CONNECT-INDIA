const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_donor_1";
const BOB_UID = "bob_ngo_2";
const ADMIN_UID = "admin_team_1";
const ADMIN_EMAIL = "chethan.r.kulkarni@gmail.com";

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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

// --- 1. UNAUTHENTICATED ACCESS TESTS ---

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("ngos").where("approvalStatus", "==", "approved").get()
  );
  await assertFails(
    unauthDb.collection("donations").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("reports").where("reporterUserId", "==", ALICE_UID).get()
  );
});

// --- 2. USER PROFILE & SAVED NGOS (PII ISOLATION) ---

test("User profile create, partial update, cross-user isolation, and role escalation guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  // Valid create matching UserProfileRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Asha Rao",
      email: "asha@example.com",
      phone: "+91 9876543210",
      city: "Bengaluru",
      state: "Karnataka",
      role: "donor",
      interests: ["Education", "Food"],
      languageCode: "en",
      textScaleLevel: "normal",
      hideNameOnDonations: false,
      totalDonatedInr: 0,
      volunteerHours: 0,
      givingStreakDays: 0,
      notifyUpdates: true,
      notifyTaxReminder: true,
      biometricLock: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "kn",
      textScaleLevel: "large",
      updatedAt: pastDate(1000),
    })
  );

  // Reject self-assigning admin role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Cross-user PII read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      city: "Mumbai",
      updatedAt: pastDate(500),
    })
  );

  // Saved NGOs subcollection (no existing() in list rule)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_ngos")
      .doc("ngo_01")
      .set({
        ngoId: "ngo_01",
        ngoName: "Akshaya Annadan Trust",
        city: "Bengaluru",
        state: "Karnataka",
        primaryCause: "Food",
        trustScore: 95,
        verifiedBadge: true,
        createdAt: pastDate(1000),
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_ngos").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_ngos").get()
  );
});

// --- 3. NGO DIRECTORY & ADMIN VERIFICATION ---

test("NGO submission enforces pending state for non-admins; verified admin approves; unfiltered list fails", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const created = pastDate(5000);
  const baseNgoPayload = {
    ownerUserId: BOB_UID,
    name: "Namma Vidya Kendra",
    tagline: "Free evening classes for children",
    description: "Supporting 400 children with books and meals.",
    primaryCause: "Education",
    causes: ["Education", "Children"],
    city: "Mysuru",
    district: "Mysuru",
    state: "Karnataka",
    pincode: "570001",
    registrationNumber: "KA/2018/009412",
    darpanId: "KA/2019/0214567",
    has12A: true,
    has80G: true,
    hasFcra: false,
    yearStarted: 2018,
    teamSize: 18,
    peopleHelped: 1400,
    trustScore: 80,
    ratingAverage: 4.7,
    ratingCount: 12,
    approvalStatus: "pending",
    verifiedBadge: false,
    disasterRelief: false,
    bankVerified: false,
    monthlyNeeds: ["School bags", "Notebooks"],
    createdAt: created,
    updatedAt: created,
  };

  // Non-admin cannot self-approve or forge verifiedBadge
  await assertFails(
    bobDb.collection("ngos").doc("ngo_custom_1").set({
      ...baseNgoPayload,
      approvalStatus: "approved",
      verifiedBadge: true,
    })
  );

  // Non-admin valid pending NGO submission succeeds
  await assertSucceeds(
    bobDb.collection("ngos").doc("ngo_custom_1").set(baseNgoPayload)
  );

  // Spoofed unverified admin email cannot approve
  await assertFails(
    spoofedAdminDb.collection("ngos").doc("ngo_custom_1").update({
      approvalStatus: "approved",
      verifiedBadge: true,
      bankVerified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Real verified admin approves NGO
  await assertSucceeds(
    realAdminDb.collection("ngos").doc("ngo_custom_1").update({
      approvalStatus: "approved",
      verifiedBadge: true,
      bankVerified: true,
      trustScore: 94,
      updatedAt: pastDate(1000),
    })
  );

  // Filtered query matching Kotlin repository succeeds
  await assertSucceeds(
    aliceDb.collection("ngos").where("approvalStatus", "==", "approved").get()
  );

  // Unfiltered query on top-level ngos fails for non-admin
  await assertFails(aliceDb.collection("ngos").get());
});

// --- 4. DONATIONS & RECEIPTS (TERMINAL STATE LOCKING) ---

test("Donations enforce user scoping, query filters, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("donations").doc("don_01").set({
      userId: ALICE_UID,
      ngoId: "ngo_01",
      ngoName: "Akshaya Annadan Trust",
      ngoCity: "Bengaluru",
      donorDisplayName: "Asha Rao",
      amountInr: 500,
      currency: "INR",
      frequency: "monthly",
      paymentMethod: "UPI (GPay)",
      donationType: "money",
      anonymous: false,
      receiptNumber: "NGO-80G-2026-001",
      tax80GEligible: true,
      status: "completed",
      whereMoneyWentSummary: "85% meals, 10% kitchen fuel, 5% transport",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Query aligned with Kotlin repository succeeds
  await assertSucceeds(
    aliceDb.collection("donations").where("userId", "==", ALICE_UID).get()
  );
  // Unfiltered query rejected
  await assertFails(aliceDb.collection("donations").get());
  // Cross-user read rejected
  await assertFails(bobDb.collection("donations").doc("don_01").get());

  // User pauses then cancels monthly donation
  await assertSucceeds(
    aliceDb.collection("donations").doc("don_01").update({
      status: "paused",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("donations").doc("don_01").update({
      status: "cancelled",
      updatedAt: pastDate(500),
    })
  );
  // Terminal state lock: once cancelled, user cannot reopen
  await assertFails(
    aliceDb.collection("donations").doc("don_01").update({
      status: "completed",
      updatedAt: pastDate(100),
    })
  );
});

// --- 5. VOLUNTEERING, CAMPAIGNS & REPORTS ---

test("Volunteer applications and grievance reports enforce user ownership and admin review", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("volunteer_applications").doc("app_01").set({
      userId: ALICE_UID,
      opportunityId: "vol_01",
      ngoId: "ngo_01",
      ngoName: "Akshaya Annadan Trust",
      opportunityTitle: "Weekend Meal Packing",
      volunteerName: "Asha Rao",
      skill: "Field Help",
      hoursLogged: 0,
      under18ParentConsent: false,
      status: "applied",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("volunteer_applications")
      .where("userId", "==", ALICE_UID)
      .get()
  );
  await assertFails(
    bobDb.collection("volunteer_applications").doc("app_01").get()
  );

  // Grievance report
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_01").set({
      reporterUserId: ALICE_UID,
      targetNgoId: "ngo_01",
      targetNgoName: "Akshaya Annadan Trust",
      reason: "Wrong phone number",
      details: "Phone number did not connect.",
      status: "open",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Non-admin cannot resolve report
  await assertFails(
    aliceDb.collection("reports").doc("rep_01").update({
      status: "resolved",
      updatedAt: pastDate(500),
    })
  );
  // Admin can resolve report
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_01").update({
      status: "resolved",
      updatedAt: pastDate(500),
    })
  );
});

// --- 6. SUPER-APP: CONFIDENTIAL BENEFICIARY HELP REQUESTS ---

test("Public help requests isolate beneficiary records and block self-approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("serviceRequests").doc("req_01").set({
      requesterUid: ALICE_UID,
      requesterName: "Asha Rao",
      contactPhone: "+91 9876500000",
      category: "Medical Assistance",
      city: "Bengaluru",
      description: "Need insulin and monthly doctor checkup support.",
      confidentialNotes: "BPL card holder, Ward 14",
      urgency: "urgent",
      workflowStatus: "submitted",
      coordinatorNote: "",
      assignedVolunteerName: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Beneficiary can query own requests
  await assertSucceeds(
    aliceDb.collection("serviceRequests").where("requesterUid", "==", ALICE_UID).get()
  );

  // Another user CANNOT read or list beneficiary's confidential request
  await assertFails(bobDb.collection("serviceRequests").doc("req_01").get());
  await assertFails(bobDb.collection("serviceRequests").get());

  // Beneficiary CANNOT self-approve workflow stage
  await assertFails(
    aliceDb.collection("serviceRequests").doc("req_01").update({
      workflowStatus: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Verified Admin advances workflow stage
  await assertSucceeds(
    adminDb.collection("serviceRequests").doc("req_01").update({
      workflowStatus: "under_review",
      coordinatorNote: "Verified by local coordinator",
      assignedVolunteerName: "Ravi Kumar",
      updatedAt: pastDate(500),
    })
  );
});

// --- 7. SUPER-APP: EMERGENCY LOCATION CONSENT & RESCUE CERTIFICATION GUARD ---

test("Emergencies enforce location consent and block self-certification for hazardous rescue", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = pastDate(4000);

  // Reject GPS coordinates when locationConsentGranted == false
  await assertFails(
    aliceDb.collection("emergencies").doc("em_bad").set({
      reporterUid: ALICE_UID,
      reporterName: "Asha",
      category: "Floods",
      title: "Water logging",
      description: "Road submerged",
      city: "Kodagu",
      address: "Main Road",
      locationConsentGranted: false,
      latitude: 12.42,
      longitude: 75.73,
      severity: "critical",
      sosTriggered: true,
      hazardousRescueRequired: true,
      reliefRequirements: "Food, boats",
      shelterLocation: "Govt School",
      vehicleNeeded: true,
      status: "reported",
      assignedResponderUids: [],
      photoRefName: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid emergency incident with explicit consent succeeds
  await assertSucceeds(
    aliceDb.collection("emergencies").doc("em_01").set({
      reporterUid: ALICE_UID,
      reporterName: "Asha",
      category: "Floods",
      title: "Kodagu Flood Relief",
      description: "12 families stranded near bridge",
      city: "Kodagu",
      address: "Madikeri Road",
      locationConsentGranted: true,
      latitude: 12.42,
      longitude: 75.73,
      severity: "critical",
      sosTriggered: true,
      hazardousRescueRequired: true,
      reliefRequirements: "Drinking water, blankets",
      shelterLocation: "Town Hall",
      vehicleNeeded: true,
      status: "reported",
      assignedResponderUids: [],
      photoRefName: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Non-admin CANNOT self-register as verified_rescue
  await assertFails(
    aliceDb.collection("emergencyDeployments").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Asha",
      city: "Bengaluru",
      phone: "+91 9876543210",
      selectedSkills: ["Rescue-trained volunteer"],
      rescueTrainingCertInfo: "Self-claimed",
      availabilityActive: true,
      verificationStatus: "verified_rescue",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Pending emergency volunteer registration succeeds; admin certifies
  await assertSucceeds(
    aliceDb.collection("emergencyDeployments").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Asha",
      city: "Bengaluru",
      phone: "+91 9876543210",
      selectedSkills: ["First aid", "Food distribution"],
      rescueTrainingCertInfo: "Red Cross First Aid 2025",
      availabilityActive: true,
      verificationStatus: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("emergencyDeployments").doc(ALICE_UID).update({
      verificationStatus: "verified_rescue",
      updatedAt: pastDate(500),
    })
  );
});

// --- 8. SUPER-APP: RESTRICTED MEDICAL/CHILD PRIVACY & IMMUTABLE AUDIT LOGS ---

test("Restricted medical/child records are isolated and auditLogs are admin-only and immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const created = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("socialPrograms").doc("med_private_1").set({
      creatorUid: ALICE_UID,
      orgId: "ngo_01",
      orgName: "Health Care Trust",
      moduleType: "healthcare",
      subCategory: "Verified Blood Request",
      title: "Private patient blood requirement",
      details: "Restricted hospital ward record",
      city: "Bengaluru",
      locationAddress: "Victoria Hospital",
      scheduleText: "Today",
      capacity: 5,
      participantUids: [ALICE_UID],
      restrictedPrivacy: true,
      guardianConsentVerified: true,
      expenseInr: 0,
      status: "active",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Other user cannot read restricted medical record
  await assertFails(bobDb.collection("socialPrograms").doc("med_private_1").get());
  // Owner and admin can read it
  await assertSucceeds(aliceDb.collection("socialPrograms").doc("med_private_1").get());
  await assertSucceeds(adminDb.collection("socialPrograms").doc("med_private_1").get());

  // Audit log: non-admin denied; admin create succeeds; admin update/delete denied (immutable)
  await assertFails(
    aliceDb.collection("auditLogs").doc("log_bad").set({
      actorUid: ALICE_UID,
      actorEmail: "alice@example.com",
      roleKey: "donor",
      action: "FORGED",
      targetCollection: "ngos",
      targetId: "ngo_01",
      summary: "Attempt",
      createdAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("auditLogs").doc("log_01").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      roleKey: "super_admin",
      action: "APPROVE_NGO",
      targetCollection: "ngos",
      targetId: "ngo_01",
      summary: "Verified NGO documents",
      createdAt: created,
    })
  );
  await assertFails(adminDb.collection("auditLogs").doc("log_01").delete());
});
