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

test("Unauthenticated user cannot read or write profiles, calculations, AI settings, or conversations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("calculations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("aiSettings").doc("preferences").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").set({
      userId: ALICE_UID,
      category: "CALCULATOR",
      toolId: "scientific",
      toolName: "Calculator",
      expression: "2 + 2",
      result: "4",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, read, and update UserProfile; rejects ghost fields and invalid currency", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      appearanceMode: "DARK",
      defaultCurrency: "USD",
      angleUnit: "DEG",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      appearanceMode: "LIGHT",
      defaultCurrency: "EUR",
      angleUnit: "RAD",
      languageCode: "zh-CN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "invalid language code!",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultCurrency: "usd",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      appearanceMode: "DARK",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create, list, update, and delete CalculationRecord; rejects @DocumentId 'id' and immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("calculations");

  await assertSucceeds(col.get());

  await assertSucceeds(
    col.doc("calc_1").set({
      userId: ALICE_UID,
      category: "FINANCE",
      toolId: "loan",
      toolName: "Loan calculator",
      expression: "Loan 100000 at 6% for 3 years",
      result: "$3,042.19/mo",
      note: "Monthly amortization estimate",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    col.doc("calc_ai_1").set({
      userId: ALICE_UID,
      category: "AI",
      toolId: "gemini_ai",
      toolName: "AI Assistant",
      expression: "Solve 3x^2 - 12x + 9 = 0",
      result: "x = 1, x = 3",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(col.orderBy("createdAt", "desc").get());

  await assertSucceeds(
    col.doc("calc_1").update({
      result: "$3,042.20/mo",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    col.doc("calc_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    col.doc("calc_2").set({
      id: "calc_2",
      userId: ALICE_UID,
      category: "CALCULATOR",
      toolId: "scientific",
      toolName: "Calculator",
      expression: "sin(30)",
      result: "0.5",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(col.doc("calc_1").delete());
  await assertSucceeds(col.doc("calc_ai_1").delete());
});

test("Owner can manage AI personalization memory and multi-conversation message history", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const prefsRef = aliceDb.collection("users").doc(ALICE_UID).collection("aiSettings").doc("preferences");

  await assertSucceeds(
    prefsRef.set({
      userId: ALICE_UID,
      modelChoice: "AUTO",
      defaultMode: "DEEP_THINKING",
      responseLength: "BALANCED",
      responseStyle: "STRUCTURED",
      memoryEnabled: true,
      autoVerifyMath: true,
      ttsAutoSpeak: false,
      memoryNotes: ["Prefer Kotlin examples", "Explain algebra steps cleanly"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(prefsRef.get());

  await assertSucceeds(
    prefsRef.update({
      modelChoice: "GEMINI_4_HYDROGEN",
      defaultMode: "AUTO_MODE",
      responseLength: "DETAILED",
      memoryNotes: ["Prefer Kotlin examples", "Respond in English and Amharic"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(
    prefsRef.update({
      modelChoice: "OPENAI_GPT_4O_MINI",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Reject unconfigured external model in persisted rules
  await assertFails(
    prefsRef.update({
      modelChoice: "OPENAI_EXTERNAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "Quadratic Equations",
      mode: "AUTO_MODE",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations")
      .orderBy("updatedAt", "desc")
      .get()
  );

  await assertSucceeds(
    convRef.update({
      archived: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  const msgCol = convRef.collection("messages");
  await assertSucceeds(
    msgCol.doc("msg_1").set({
      userId: ALICE_UID,
      conversationId: "conv_1",
      role: "user",
      text: "Solve 3x^2 - 12x + 9 = 0",
      engineLabel: "",
      modelId: "",
      citationsJson: "[]",
      executedCodeJson: "[]",
      attachmentNamesJson: "[]",
      verificationNote: "",
      savedToHistory: false,
      clientOrderMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(msgCol.orderBy("clientOrderMillis", "asc").get());
  await assertSucceeds(msgCol.where("clientOrderMillis", ">=", 1700000000000).get());

  await assertSucceeds(
    msgCol.doc("msg_1").update({
      savedToHistory: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampering with message text or role on update
  await assertFails(
    msgCol.doc("msg_1").update({
      role: "model",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(msgCol.doc("msg_1").delete());
  await assertSucceeds(convRef.delete());
});

test("Cross-user access to profiles, calculations, AI settings, and conversations is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const ts = new Date(Date.now() - 10000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      appearanceMode: "DARK",
      defaultCurrency: "USD",
      angleUnit: "DEG",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("calculations").doc("bob_calc").set({
      userId: BOB_UID,
      category: "CONVERTER",
      toolId: "length",
      toolName: "Length converter",
      expression: "10 m -> ft",
      result: "32.80839895 ft",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("conversations").doc("bob_conv").set({
      userId: BOB_UID,
      title: "Private Research",
      mode: "DEEP_RESEARCH",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("calculations").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("aiSettings").doc("preferences").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("conversations").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("conversations").doc("bob_conv").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("conversations").doc("bob_conv").delete());
});
