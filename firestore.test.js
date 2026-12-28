const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_student_1";
const BOB = "bob_student_2";
const CAROL = "carol_student_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleQuestion(idx = 0) {
  return {
    text: `Асуулт ${idx + 1}: Монгол улсын нийслэл?`,
    options: ["Улаанбаатар", "Дархан", "Эрдэнэт", "Чойбалсан"],
    correctIndex: 0,
    timeLimitSec: 20,
    points: 1000,
    explanation: "Улаанбаатар нь Монгол улсын нийслэл юм.",
  };
}

function validQuizPayload(ownerId, sharedPublic = true) {
  const ts = new Date(Date.now() - 5000);
  return {
    ownerId,
    ownerName: "Бат-Эрдэнэ",
    title: "Монголын түүх сорил",
    description: "Сурагчдад зориулсан сонирхолтой асуултууд",
    category: "Түүх",
    colorHex: "#E21B3C",
    sharedPublic,
    questionCount: 1,
    questions: [sampleQuestion(0)],
    playsCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoomPayload(pin, hostId) {
  const ts = new Date(Date.now() - 5000);
  return {
    pin,
    hostId,
    hostName: "Алиса",
    quizId: "quiz_1",
    quizTitle: "Монголын түүх сорил",
    category: "Түүх",
    status: "waiting",
    currentQuestionIndex: 0,
    questionCount: 1,
    questions: [sampleQuestion(0)],
    memberUids: [hostId],
    players: {
      [hostId]: {
        displayName: "Алиса",
        avatarIndex: 0,
        score: 0,
        streak: 0,
        correctCount: 0,
        lastAnswerIndex: -1,
        lastQuestionIndex: -1,
        lastPointsEarned: 0,
      },
    },
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("quizzes").where("sharedPublic", "==", true).get());
  await assertFails(unauth.collection("rooms").doc("482913").get());
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("quizzes").doc("q1").set(validQuizPayload(ALICE)));
});

test("User profile and match results enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Алиса",
      avatarIndex: 1,
      totalGames: 0,
      totalWins: 0,
      totalScore: 0,
      bestStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ displayName: "Hack", updatedAt: ts }));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("results").doc("res_1").set({
      userId: ALICE,
      quizId: "starter_geo",
      quizTitle: "Дэлхийн газарзүй",
      category: "Ерөнхий",
      mode: "SOLO",
      score: 4200,
      correctCount: 5,
      totalQuestions: 6,
      bestStreak: 4,
      rank: 1,
      createdAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("results").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("results").get());
});

test("Quizzes enforce ownership, aligned queries, and safe public playCount increment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("quizzes").doc("quiz_pub").set(validQuizPayload(ALICE, true)));
  await assertSucceeds(aliceDb.collection("quizzes").doc("quiz_priv").set(validQuizPayload(ALICE, false)));

  // Reject spoofed ownerId or ghost field or `@DocumentId` id field
  await assertFails(aliceDb.collection("quizzes").doc("quiz_bad").set({ ...validQuizPayload(BOB, true) }));
  await assertFails(aliceDb.collection("quizzes").doc("quiz_id").set({ id: "quiz_id", ...validQuizPayload(ALICE, true) }));

  // Aligned list queries succeed; unfiltered list fails
  await assertSucceeds(bobDb.collection("quizzes").where("sharedPublic", "==", true).get());
  await assertSucceeds(aliceDb.collection("quizzes").where("ownerId", "==", ALICE).get());
  await assertFails(bobDb.collection("quizzes").get());
  await assertFails(bobDb.collection("quizzes").doc("quiz_priv").get());

  // Bob can increment playsCount by +1 on public quiz, cannot change title
  await assertSucceeds(bobDb.collection("quizzes").doc("quiz_pub").update({ playsCount: 1, updatedAt: ts }));
  await assertFails(bobDb.collection("quizzes").doc("quiz_pub").update({ playsCount: 99, updatedAt: ts }));
  await assertFails(bobDb.collection("quizzes").doc("quiz_pub").update({ title: "Hijacked", updatedAt: ts }));
});

test("Live room supports PIN lookup, join, isolated player answer updates, host flow, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL).firestore();
  const ts = new Date(Date.now() - 1000);
  const pin = "482913";

  await assertSucceeds(aliceDb.collection("rooms").doc(pin).set(validRoomPayload(pin, ALICE)));

  // Unfiltered list fails; memberUids query succeeds for Alice
  await assertFails(bobDb.collection("rooms").get());
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE).get());

  // Bob finds room by exact PIN and joins
  await assertSucceeds(bobDb.collection("rooms").doc(pin).get());
  await assertSucceeds(
    bobDb.collection("rooms").doc(pin).update({
      memberUids: [ALICE, BOB],
      [`players.${BOB}`]: {
        displayName: "Боб",
        avatarIndex: 2,
        score: 0,
        streak: 0,
        correctCount: 0,
        lastAnswerIndex: -1,
        lastQuestionIndex: -1,
        lastPointsEarned: 0,
      },
      updatedAt: ts,
    })
  );

  // Carol cannot start game
  await assertFails(carolDb.collection("rooms").doc(pin).update({ status: "playing", updatedAt: ts }));

  // Alice starts game
  await assertSucceeds(
    aliceDb.collection("rooms").doc(pin).update({
      status: "playing",
      currentQuestionIndex: 0,
      questionStartedAt: ts,
      updatedAt: ts,
    })
  );

  // Bob submits only his own answer/score; cannot overwrite Alice's score
  await assertSucceeds(
    bobDb.collection("rooms").doc(pin).update({
      [`players.${BOB}`]: {
        displayName: "Боб",
        avatarIndex: 2,
        score: 850,
        streak: 1,
        correctCount: 1,
        lastAnswerIndex: 0,
        lastQuestionIndex: 0,
        lastPointsEarned: 850,
      },
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc(pin).update({
      [`players.${ALICE}`]: {
        displayName: "Алиса",
        avatarIndex: 0,
        score: 0,
        streak: 0,
        correctCount: 0,
        lastAnswerIndex: 2,
        lastQuestionIndex: 0,
        lastPointsEarned: 0,
      },
      updatedAt: ts,
    })
  );

  // Alice finishes room; further updates blocked by terminal state lock
  await assertSucceeds(aliceDb.collection("rooms").doc(pin).update({ status: "finished", updatedAt: ts }));
  await assertFails(aliceDb.collection("rooms").doc(pin).update({ status: "playing", updatedAt: ts }));
});

test("Future timestamp tampering is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const future = new Date(Date.now() + 60000);
  const badQuiz = { ...validQuizPayload(ALICE, true), createdAt: future, updatedAt: future };
  await assertFails(aliceDb.collection("quizzes").doc("quiz_future").set(badQuiz));
});
