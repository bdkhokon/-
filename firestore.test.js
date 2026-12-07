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

test("Unauthenticated user cannot read or write any shop data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      shopName: "আমার দোকান",
      planName: "বেসিক",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/products/prod_1`).set({
      userId: ALICE_UID,
      name: "মিনিকেট চাল",
      costPrice: 65,
      sellPrice: 72,
      stock: 50,
      barcode: "10000001",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create and update shop profile, products, sales, purchases, expenses, and dues", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // ShopProfile
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      shopName: "করিম স্টোর",
      planName: "বেসিক",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      shopName: "নিউ করিম স্টোর",
      updatedAt: updated,
    })
  );

  // Product create + partial update (stock decrement/cost update)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).set({
      userId: ALICE_UID,
      name: "সয়াবিন তেল ১ লিটার",
      costPrice: 155,
      sellPrice: 168,
      stock: 20,
      barcode: "89012345",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_1`).update({
      stock: 18,
      updatedAt: updated,
    })
  );

  // List queries matching Kotlin Repository
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/products`).get());

  // Sale create
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/sales/sale_1`).set({
      userId: ALICE_UID,
      total: 336,
      paid: 300,
      itemCount: 2,
      profit: 26,
      customerName: "রহিম",
      items: [{ name: "সয়াবিন তেল ১ লিটার", quantity: 2, price: 168 }],
      createdAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/sales`).get());

  // Purchase create (references existing product prod_1)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/purchases/pur_1`).set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "সয়াবিন তেল ১ লিটার",
      quantity: 10,
      unitCost: 154,
      totalCost: 1540,
      createdAt: created,
    })
  );

  // Expense create
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`).set({
      userId: ALICE_UID,
      title: "দোকান ভাড়া",
      amount: 5000,
      createdAt: created,
    })
  );

  // CustomerDue create + update + DueCollection create
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dues/due_1`).set({
      userId: ALICE_UID,
      customerName: "রহিম",
      phone: "01700000000",
      amount: 36,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dues/due_1`).update({
      amount: 0,
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dueCollections/col_1`).set({
      userId: ALICE_UID,
      customerName: "রহিম",
      amount: 36,
      createdAt: created,
    })
  );
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 10000);
    await db.doc(`users/${BOB_UID}/products/bob_p1`).set({
      userId: BOB_UID,
      name: "Bob Product",
      costPrice: 10,
      sellPrice: 15,
      stock: 5,
      barcode: "11111111",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/products`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/products/bob_p1`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/products/bob_p1`).update({
      stock: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects shadow fields, @DocumentId id injection, immutable field mutation, and invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Rejects extra `id` field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_bad_id`).set({
      id: "prod_bad_id",
      userId: ALICE_UID,
      name: "Test",
      costPrice: 10,
      sellPrice: 20,
      stock: 5,
      barcode: "12345",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Rejects future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_future`).set({
      userId: ALICE_UID,
      title: "Future",
      amount: 100,
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Rejects purchase referencing nonexistent product
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/purchases/pur_orphan`).set({
      userId: ALICE_UID,
      productId: "missing_prod",
      productName: "Ghost",
      quantity: 5,
      unitCost: 10,
      totalCost: 50,
      createdAt: created,
    })
  );

  // Setup valid product then reject createdAt mutation on update
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_ok`).set({
      userId: ALICE_UID,
      name: "Valid",
      costPrice: 10,
      sellPrice: 15,
      stock: 5,
      barcode: "55555",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_ok`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
