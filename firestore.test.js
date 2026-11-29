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

test("Unauthenticated user cannot read or write any QA Lab collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("testCases").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bugReports")
      .doc("bug_1")
      .set({
        userId: ALICE_UID,
        title: "Unauthorized bug",
        description: "desc",
        stepsToReproduce: "1. open",
        expectedResult: "pass",
        actualResult: "fail",
        environment: "Android 15",
        severity: "HIGH",
        priority: "P1",
        status: "NEW",
        linkedTestCaseId: "",
        attachmentNote: "",
        qualityScore: 80,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Authenticated owner can create and partially update profile, and rejects cross-user or ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      xp: 0,
      streakDays: 1,
      testsExecuted: 0,
      bugsReported: 0,
      scriptsCompleted: 0,
      darkThemeEnabled: true,
      completedLessonIds: [],
      completedChallengeIds: [],
      unlockedAchievements: [],
      completedProjectIds: [],
      lastModuleRoute: "dashboard",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      testsExecuted: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xp: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner CRUD works for testCases, bugReports, apiRequests, automationScripts, testProjects, and activities", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // 1. TestCase
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("testCases")
      .doc("tc_1")
      .set({
        userId: ALICE_UID,
        title: "Verify empty password validation",
        scenario: "Login form negative test",
        steps: "1. Enter username\n2. Leave password blank\n3. Tap Login",
        testData: "user=qa_tester, pass=''",
        expectedResult: "Validation error shown",
        status: "FAIL",
        comment: "App logged in with blank password",
        moduleTag: "Login Portal",
        projectId: "proj_auth",
        linkedBugId: "",
        createdAt: created,
        updatedAt: updated,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("testCases")
      .doc("tc_1")
      .update({
        status: "PASS",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testCases").get()
  );

  // Reject @DocumentId "id" injection
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("testCases")
      .doc("tc_2")
      .set({
        id: "tc_2",
        userId: ALICE_UID,
        title: "Bad payload",
        scenario: "",
        steps: "1. Open",
        testData: "",
        expectedResult: "Should fail",
        status: "PENDING",
        comment: "",
        moduleTag: "Login Portal",
        projectId: "",
        linkedBugId: "",
        createdAt: created,
        updatedAt: updated,
      })
  );

  // 2. BugReport
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bugReports")
      .doc("bug_1")
      .set({
        userId: ALICE_UID,
        title: "Login succeeds with empty password",
        description: "Submitting valid email with blank password bypasses auth.",
        stepsToReproduce: "1. Open Login\n2. Enter email\n3. Tap Sign In",
        expectedResult: "Error prompt for missing password",
        actualResult: "User redirected to dashboard",
        environment: "QA Lab Simulator v1.0",
        severity: "CRITICAL",
        priority: "P0",
        status: "OPEN",
        linkedTestCaseId: "tc_1",
        attachmentNote: "Screenshot captured",
        qualityScore: 95,
        createdAt: created,
        updatedAt: updated,
      })
  );

  // 3. ApiRequest
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("apiRequests")
      .doc("req_1")
      .set({
        userId: ALICE_UID,
        name: "Get Users",
        folderName: "User API",
        method: "GET",
        url: "{{baseUrl}}/api/users",
        headersText: "Accept: application/json",
        queryParamsText: "",
        authType: "NONE",
        authValue: "",
        bodyText: "",
        testScript: "expect(status).toBe(200)",
        createdAt: created,
        updatedAt: updated,
      })
  );

  // 4. AutomationScript
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("automationScripts")
      .doc("script_1")
      .set({
        userId: ALICE_UID,
        title: "Playwright Login Test",
        framework: "PLAYWRIGHT",
        code: "test('Login', async ({ page }) => { await page.goto('/login'); });",
        lastStatus: "PASSED",
        lastOutput: "1 passed",
        createdAt: created,
        updatedAt: updated,
      })
  );

  // 5. TestProject
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("testProjects")
      .doc("proj_1")
      .set({
        userId: ALICE_UID,
        name: "E-Commerce Checkout",
        domain: "E-commerce",
        description: "Cart and payment validation",
        planSummary: "Smoke + Regression",
        suiteCount: 3,
        totalCases: 12,
        passedCases: 9,
        failedCases: 2,
        blockedCases: 1,
        createdAt: created,
        updatedAt: updated,
      })
  );

  // 6. Activity
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("activities")
      .doc("act_1")
      .set({
        userId: ALICE_UID,
        title: "Completed Login Defect Hunt",
        module: "Manual Testing",
        xpEarned: 50,
        outcome: "PASS",
        createdAt: created,
      })
  );

  // Cross-user list/get denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bugReports").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("apiRequests")
      .doc("req_1")
      .get()
  );
});
