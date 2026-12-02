const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;

before(async () => {
  const rules = fs.readFileSync("firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: "demo-no-project",
    firestore: {
      rules,
      host: "127.0.0.1",
      port: 8085
    }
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

test("unauthenticated user cannot read or write", async () => {
  const unauthedDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthedDb.collection("users").doc("user1").get());
  await assertFails(unauthedDb.collection("users").doc("user1").collection("transactions").add({
    userId: "user1",
    amount: 50,
    type: "EXPENSE"
  }));
});

test("authenticated user can read and write their own data", async () => {
  const user1Db = testEnv.authenticatedContext("user1").firestore();
  const txRef = user1Db.collection("users").doc("user1").collection("transactions").doc("tx1");
  await assertSucceeds(txRef.set({
    userId: "user1",
    amount: 120.5,
    type: "EXPENSE"
  }));
  await assertSucceeds(txRef.get());
});

test("authenticated user cannot access another user data", async () => {
  const user1Db = testEnv.authenticatedContext("user1").firestore();
  const user2Ref = user1Db.collection("users").doc("user2").collection("transactions").doc("tx2");
  await assertFails(user2Ref.set({
    userId: "user2",
    amount: 50,
    type: "EXPENSE"
  }));
  await assertFails(user2Ref.get());
});
