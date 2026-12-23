const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "owner_alice";
const BOB = "other_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (ms = 5000) => new Date(Date.now() - ms);
const futureTs = () => new Date(Date.now() + 60000);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleSettings(uid, ts = pastTs()) {
  return {
    userId: uid,
    shopName: "متجر النور",
    phone: "0599123456",
    currency: "₪",
    countryCode: "972",
    allowNegativeStock: true,
    seededDemo: false,
    nextSaleNo: 1,
    nextReturnNo: 1,
    nextPurchaseNo: 1,
    nextVoucherNo: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleProduct(uid, ts = pastTs()) {
  return {
    userId: uid,
    name: "زيت زيتون بكر",
    category: "مواد غذائية",
    barcode: "6291041500213",
    unit: "علبة",
    price: 45.0,
    cost: 32.0,
    stock: 20.0,
    lowStockAlert: 5.0,
    colorIndex: 0,
    hasBigUnit: true,
    bigUnitName: "كرتونة",
    bigUnitFactor: 12.0,
    bigUnitPrice: 510.0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated requests are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const base = db.collection("users").doc(ALICE);
  await assertFails(base.collection("products").get());
  await assertFails(base.collection("invoices").get());
  await assertFails(base.collection("settings").doc("shop").set(sampleSettings(ALICE)));
  await assertFails(base.collection("products").doc("p1").set(sampleProduct(ALICE)));
});

test("Cross-user read, list, update, and delete are strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore().collection("users").doc(BOB);
    await db.collection("products").doc("p1").set(sampleProduct(BOB));
    await db.collection("customers").doc("c1").set({
      userId: BOB,
      name: "أحمد",
      phone: "0599000000",
      notes: "",
      openingBalance: 100.0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE).firestore().collection("users").doc(BOB);
  await assertFails(alice.collection("products").get());
  await assertFails(alice.collection("products").doc("p1").get());
  await assertFails(alice.collection("products").doc("p1").update({ price: 1, updatedAt: pastTs(1000) }));
  await assertFails(alice.collection("customers").doc("c1").delete());
  await assertFails(alice.collection("products").doc("p2").set(sampleProduct(ALICE)));
});

test("Owner can manage settings, accounts, products, parties, and held carts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const base = aliceDb.collection("users").doc(ALICE);
  const t0 = pastTs(10000);
  const t1 = pastTs(1000);

  await assertSucceeds(base.collection("settings").doc("shop").set(sampleSettings(ALICE, t0)));
  await assertSucceeds(base.collection("settings").doc("shop").update({ shopName: "سوبرماركت البركة", nextSaleNo: 2, updatedAt: t1 }));
  await assertSucceeds(base.collection("settings").doc("shop").update({ ownerPasswordEnabled: true, ownerPasswordHash: "a".repeat(64), updatedAt: t1 }));
  await assertFails(base.collection("settings").doc("shop").update({ ownerPasswordEnabled: "yes", updatedAt: t1 }));
  await assertFails(base.collection("settings").doc("shop").update({ createdAt: t1, updatedAt: t1 }));

  // Legacy account doc without isDefault / note can be created and batch-updated
  await assertSucceeds(base.collection("accounts").doc("a_cash").set({
    userId: ALICE,
    name: "نقدي",
    type: "cash",
    openingBalance: 500,
    createdAt: t0,
    updatedAt: t0,
  }));
  // New account doc with isDefault & note
  await assertSucceeds(base.collection("accounts").doc("a_jawwalpay").set({
    userId: ALICE,
    name: "جوال بي",
    type: "wallet",
    openingBalance: 100,
    isDefault: true,
    note: "رقم المحفظة 0599",
    createdAt: t0,
    updatedAt: t0,
  }));
  // Batch update toggling isDefault & checkoutEnabled across legacy & new docs succeeds
  const accBatch = aliceDb.batch();
  accBatch.update(base.collection("accounts").doc("a_jawwalpay"), { isDefault: false, checkoutEnabled: true, updatedAt: t1 });
  accBatch.update(base.collection("accounts").doc("a_cash"), { isDefault: true, checkoutEnabled: false, note: "الصندوق الرئيسي", updatedAt: t1 });
  await assertSucceeds(accBatch.commit());

  // Reject invalid account types, invalid isDefault/checkoutEnabled, oversized note, or ghost fields
  await assertFails(base.collection("accounts").doc("a_bad").set({
    userId: ALICE,
    name: "حساب غريب",
    type: "crypto",
    openingBalance: 0,
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertFails(base.collection("accounts").doc("a_cash").update({ isDefault: "yes", updatedAt: t1 }));
  await assertFails(base.collection("accounts").doc("a_cash").update({ checkoutEnabled: "yes", updatedAt: t1 }));
  await assertFails(base.collection("accounts").doc("a_cash").update({ note: "x".repeat(201), updatedAt: t1 }));
  await assertFails(base.collection("accounts").doc("a_cash").update({ extraField: 123, updatedAt: t1 }));

  await assertSucceeds(base.collection("products").doc("p1").set(sampleProduct(ALICE, t0)));
  await assertSucceeds(base.collection("products").doc("p1").update({ stock: 18, updatedAt: t1 }));
  await assertSucceeds(base.collection("products").get());

  // Reject ghost field and @DocumentId `id` field
  await assertFails(base.collection("products").doc("p2").set({ ...sampleProduct(ALICE, t0), id: "p2" }));
  await assertFails(base.collection("products").doc("p3").set({ ...sampleProduct(ALICE, t0), isVerified: true }));
  // Reject future timestamp
  await assertFails(base.collection("products").doc("p4").set(sampleProduct(ALICE, futureTs())));

  await assertSucceeds(base.collection("customers").doc("c1").set({
    userId: ALICE,
    name: "خالد محمود",
    phone: "0599111222",
    notes: "زبون دائم",
    openingBalance: 120.5,
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertSucceeds(base.collection("suppliers").doc("s1").set({
    userId: ALICE,
    name: "شركة الوادي للتوزيع",
    phone: "0599333444",
    notes: "",
    openingBalance: 450,
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertSucceeds(base.collection("held_carts").doc("h1").set({
    userId: ALICE,
    label: "طلب #1",
    customerId: "",
    customerName: "عميل نقدي",
    discount: 0,
    items: [{ productId: "p1", name: "زيت زيتون بكر", unit: "علبة", unitMode: "small", factor: 1, qty: 2, price: 45, cost: 32 }],
    createdAt: t0,
    updatedAt: t0,
  }));
});

test("Invoices, purchases, and vouchers allow creation and notes update, but lock amounts", async () => {
  const base = testEnv.authenticatedContext(ALICE).firestore().collection("users").doc(ALICE);
  const t0 = pastTs(10000);
  const t1 = pastTs(1000);

  await assertSucceeds(base.collection("invoices").doc("inv_1").set({
    userId: ALICE,
    number: "S-0001",
    kind: "sale",
    customerId: "c1",
    customerName: "خالد محمود",
    items: [{ productId: "p1", name: "زيت زيتون بكر", unit: "علبة", unitMode: "small", factor: 1, qty: 2, price: 45, cost: 32 }],
    subtotal: 90,
    discount: 5,
    total: 85,
    paid: 50,
    payments: [{ accountId: "a_cash", accountName: "الصندوق الرئيسي", amount: 50 }],
    profit: 21,
    notes: "",
    originalInvoiceId: "",
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertSucceeds(base.collection("invoices").doc("inv_1").update({ notes: "تم التسليم", updatedAt: t1 }));
  await assertFails(base.collection("invoices").doc("inv_1").update({ total: 10, updatedAt: t1 }));

  await assertSucceeds(base.collection("purchases").doc("pur_1").set({
    userId: ALICE,
    number: "P-0001",
    supplierId: "s1",
    supplierName: "شركة الوادي",
    items: [{ productId: "p1", name: "زيت زيتون بكر", unit: "كرتونة", unitMode: "big", factor: 12, qty: 1, price: 384, cost: 384 }],
    total: 384,
    paid: 200,
    payments: [{ accountId: "a_cash", accountName: "الصندوق الرئيسي", amount: 200 }],
    notes: "",
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertFails(base.collection("purchases").doc("pur_1").update({ paid: 384, updatedAt: t1 }));

  await assertSucceeds(base.collection("vouchers").doc("v_1").set({
    userId: ALICE,
    number: "V-0001",
    kind: "receipt",
    partyType: "customer",
    partyId: "c1",
    partyName: "خالد محمود",
    accountId: "a_cash",
    toAccountId: "",
    category: "",
    amount: 35,
    notes: "دفعة من الحساب",
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertFails(base.collection("vouchers").doc("v_2").set({
    userId: ALICE,
    number: "V-0002",
    kind: "expense",
    partyType: "none",
    partyId: "",
    partyName: "",
    accountId: "a_cash",
    toAccountId: "",
    category: "كهرباء",
    amount: 0,
    notes: "zero amount rejected",
    createdAt: t0,
    updatedAt: t0,
  }));
});

const crypto = require("node:crypto");
const sha256 = (s) => crypto.createHash("sha256").update(s).digest("hex");

test("Licensing config, shop licenses, and atomic device-bound code redemption follow zero-trust rules", async () => {
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: "ameenwafi93@gmail.com", email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE, { email: "shop1@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB, { email: "shop2@example.com", email_verified: true })
    .firestore();
  const t0 = pastTs(10000);
  const t1 = pastTs(1000);
  const masterHash = sha256("gaza2016@#$");
  const codeHash = sha256("GZ-CODE-001");

  // Non-admin cannot write licensing config
  await assertFails(
    aliceDb.collection("app_config").doc("licensing").set({
      mode: "disabled",
      defaultPlan: "monthly",
      whatsappNumber: "",
      masterCodeHash: masterHash,
      updatedAt: t0,
    }),
  );

  // Admin can write licensing config; signed-in users can get it, not list it
  await assertSucceeds(
    adminDb.collection("app_config").doc("licensing").set({
      mode: "required",
      defaultPlan: "monthly",
      whatsappNumber: "970591234567",
      masterCodeHash: masterHash,
      updatedAt: t0,
    }),
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("licensing").get());
  await assertFails(aliceDb.collection("app_config").get());

  // User registers pending license; cannot self-activate without code
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE).set({
      userId: ALICE,
      email: "shop1@example.com",
      shopName: "متجر النور",
      deviceId: "GZ-1111-AAAA",
      status: "active",
      plan: "lifetime",
      expiresAtMillis: 0,
      redeemedCodeHash: "",
      note: "",
      createdAt: t0,
      updatedAt: t0,
    }),
  );
  await assertSucceeds(
    aliceDb.collection("licenses").doc(ALICE).set({
      userId: ALICE,
      email: "shop1@example.com",
      shopName: "متجر النور",
      deviceId: "GZ-1111-AAAA",
      status: "pending",
      plan: "monthly",
      expiresAtMillis: 0,
      redeemedCodeHash: "",
      note: "",
      createdAt: t0,
      updatedAt: t0,
    }),
  );

  // Normal users cannot list all licenses or read another user's license
  await assertFails(aliceDb.collection("licenses").get());
  await assertFails(bobDb.collection("licenses").doc(ALICE).get());
  await assertSucceeds(adminDb.collection("licenses").get());

  // Admin creates a single-use yearly code bound to Alice's device
  await assertSucceeds(
    adminDb.collection("activation_codes").doc(codeHash).set({
      label: "متجر النور",
      plan: "yearly",
      durationDays: 365,
      targetDeviceId: "GZ-1111-AAAA",
      used: false,
      usedByUid: "",
      usedByDevice: "",
      createdAt: t0,
    }),
  );
  await assertFails(aliceDb.collection("activation_codes").get());
  await assertSucceeds(aliceDb.collection("activation_codes").doc(codeHash).get());

  // Bob with wrong deviceId cannot redeem Alice's device-bound code
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("activation_codes").doc(codeHash), {
    used: true,
    usedByUid: BOB,
    usedByDevice: "GZ-9999-BBBB",
    usedAt: t1,
  });
  bobBatch.set(bobDb.collection("licenses").doc(BOB), {
    userId: BOB,
    email: "shop2@example.com",
    shopName: "متجر آخر",
    deviceId: "GZ-9999-BBBB",
    status: "active",
    plan: "yearly",
    expiresAtMillis: Date.now() + 365 * 86400000,
    redeemedCodeHash: codeHash,
    note: "",
    createdAt: t1,
    updatedAt: t1,
  });
  await assertFails(bobBatch.commit());

  // Alice atomically redeems her device-bound yearly code
  const aliceBatch = aliceDb.batch();
  aliceBatch.update(aliceDb.collection("activation_codes").doc(codeHash), {
    used: true,
    usedByUid: ALICE,
    usedByDevice: "GZ-1111-AAAA",
    usedAt: t1,
  });
  aliceBatch.update(aliceDb.collection("licenses").doc(ALICE), {
    email: "shop1@example.com",
    shopName: "متجر النور",
    deviceId: "GZ-1111-AAAA",
    status: "active",
    plan: "yearly",
    expiresAtMillis: Date.now() + 365 * 86400000,
    redeemedCodeHash: codeHash,
    updatedAt: t1,
  });
  await assertSucceeds(aliceBatch.commit());

  // Admin can suspend Alice remotely
  await assertSucceeds(
    adminDb.collection("licenses").doc(ALICE).update({
      status: "suspended",
      updatedAt: pastTs(500),
    }),
  );

  // Suspended user cannot self-update status back to active
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE).update({
      status: "active",
      updatedAt: pastTs(200),
    }),
  );
});

test("Audit log is strictly append-only and immutable even for owner", async () => {
  const aliceBase = testEnv.authenticatedContext(ALICE).firestore().collection("users").doc(ALICE);
  const bobBase = testEnv.authenticatedContext(BOB).firestore().collection("users").doc(ALICE);
  const t0 = pastTs(5000);
  const t1 = pastTs(1000);

  const entry = {
    userId: ALICE,
    action: "delete",
    entityType: "sale",
    entityId: "inv_1",
    entityNumber: "S-0001",
    partyName: "خالد محمود",
    amount: 120.5,
    paid: 100.0,
    summary: "حذف فاتورة مبيعات S-0001",
    details: "الأصناف: زيت زيتون × 2",
    createdAt: t0,
  };

  // Owner can append and read
  await assertSucceeds(aliceBase.collection("audit_log").doc("log_1").set(entry));
  await assertSucceeds(aliceBase.collection("audit_log").get());
  await assertSucceeds(aliceBase.collection("audit_log").doc("log_1").get());

  // Owner CANNOT edit or delete an existing log entry
  await assertFails(aliceBase.collection("audit_log").doc("log_1").update({ amount: 0, summary: "tampered" }));
  await assertFails(aliceBase.collection("audit_log").doc("log_1").delete());

  // Other user cannot read or append
  await assertFails(bobBase.collection("audit_log").get());
  await assertFails(bobBase.collection("audit_log").doc("log_2").set(entry));

  // Owner can append customer deletion audit entry and it remains immutable
  const customerDeleteEntry = {
    userId: ALICE,
    action: "delete",
    entityType: "customer",
    entityId: "c1",
    entityNumber: "",
    partyName: "خالد محمود",
    amount: 0,
    paid: 0,
    summary: "حذف عميل — خالد محمود",
    details: "عملية حذف عميل — الرصيد عند الحذف: 0.00 ₪",
    createdAt: t1,
  };
  await assertSucceeds(aliceBase.collection("audit_log").doc("log_cust_del").set(customerDeleteEntry));
  await assertFails(aliceBase.collection("audit_log").doc("log_cust_del").delete());

  // Reject invalid action / future timestamp
  await assertFails(aliceBase.collection("audit_log").doc("log_bad").set({ ...entry, action: "purge", createdAt: t1 }));
  await assertFails(aliceBase.collection("audit_log").doc("log_future").set({ ...entry, createdAt: futureTs() }));
});

test("New users get a 7-day free trial once and cannot self-extend it", async () => {
  const newDb = testEnv
    .authenticatedContext("new_user_1", { email: "trial@example.com", email_verified: true })
    .firestore();
  const t0 = pastTs(5000);
  const t1 = pastTs(1000);
  const sevenDaysMs = 7 * 86400000;

  // Reject trial longer than 8 days
  await assertFails(
    newDb.collection("licenses").doc("new_user_1").set({
      userId: "new_user_1",
      email: "trial@example.com",
      shopName: "متجر تجربة",
      deviceId: "GZ-2222-CCCC",
      status: "trial",
      plan: "trial",
      expiresAtMillis: Date.now() + 30 * 86400000,
      redeemedCodeHash: "",
      note: "",
      createdAt: t0,
      updatedAt: t0,
    }),
  );

  // Allow 7-day trial creation
  await assertSucceeds(
    newDb.collection("licenses").doc("new_user_1").set({
      userId: "new_user_1",
      email: "trial@example.com",
      shopName: "متجر تجربة",
      deviceId: "GZ-2222-CCCC",
      status: "trial",
      plan: "trial",
      expiresAtMillis: Date.now() + sevenDaysMs,
      redeemedCodeHash: "",
      note: "",
      createdAt: t0,
      updatedAt: t0,
    }),
  );

  // User cannot extend their own trial expiry or delete their license
  await assertFails(
    newDb.collection("licenses").doc("new_user_1").update({
      expiresAtMillis: Date.now() + 60 * 86400000,
      updatedAt: t1,
    }),
  );
  await assertFails(newDb.collection("licenses").doc("new_user_1").delete());
});

test("Account reset deletes non-default records and updates existing default accounts in place", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const base = aliceDb.collection("users").doc(ALICE);
  const t0 = pastTs(10000);
  const t1 = pastTs(1000);

  // Seed settings, existing default account, extra account, and a customer
  await assertSucceeds(base.collection("settings").doc("shop").set(sampleSettings(ALICE, t0)));
  await assertSucceeds(base.collection("accounts").doc("a_jawwalpay").set({
    userId: ALICE,
    name: "جوال بي",
    type: "wallet",
    openingBalance: 250,
    isDefault: true,
    checkoutEnabled: false,
    note: "old",
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertSucceeds(base.collection("accounts").doc("a_cash_2").set({
    userId: ALICE,
    name: "نقدي 2",
    type: "cash",
    openingBalance: 50,
    isDefault: false,
    checkoutEnabled: true,
    note: "",
    createdAt: t0,
    updatedAt: t0,
  }));
  await assertSucceeds(base.collection("customers").doc("c1").set({
    userId: ALICE,
    name: "خالد",
    phone: "",
    notes: "",
    openingBalance: 100,
    createdAt: t0,
    updatedAt: t0,
  }));

  // Old buggy pattern: deleting & re-setting same account doc with a new createdAt in one batch fails!
  const badBatch = aliceDb.batch();
  badBatch.delete(base.collection("accounts").doc("a_jawwalpay"));
  badBatch.set(base.collection("accounts").doc("a_jawwalpay"), {
    userId: ALICE,
    name: "جوال بي",
    type: "wallet",
    openingBalance: 0,
    isDefault: true,
    checkoutEnabled: false,
    note: "",
    createdAt: t1,
    updatedAt: t1,
  });
  await assertFails(badBatch.commit());

  // New fixed pattern: delete non-default docs first, then update existing default accounts + set missing ones + audit + settings
  const deleteBatch = aliceDb.batch();
  deleteBatch.delete(base.collection("customers").doc("c1"));
  deleteBatch.delete(base.collection("accounts").doc("a_cash_2"));
  await assertSucceeds(deleteBatch.commit());

  const finalizeBatch = aliceDb.batch();
  finalizeBatch.update(base.collection("accounts").doc("a_jawwalpay"), {
    name: "جوال بي",
    type: "wallet",
    openingBalance: 0,
    isDefault: true,
    checkoutEnabled: false,
    note: "",
    updatedAt: t1,
  });
  finalizeBatch.set(base.collection("accounts").doc("a_cash"), {
    userId: ALICE,
    name: "نقدي",
    type: "cash",
    openingBalance: 0,
    isDefault: false,
    checkoutEnabled: false,
    note: "",
    createdAt: t1,
    updatedAt: t1,
  });
  finalizeBatch.set(base.collection("audit_log").doc("reset_1"), {
    userId: ALICE,
    action: "delete",
    entityType: "reset",
    entityId: "reset",
    entityNumber: "RESET",
    partyName: "",
    amount: 0,
    paid: 0,
    summary: "تصفير بيانات المتجر (بقي سجل الحركات محفوظاً بالكامل)",
    details: "تم تصفير البيانات",
    createdAt: t1,
  });
  finalizeBatch.update(base.collection("settings").doc("shop"), {
    seededDemo: false,
    nextSaleNo: 1,
    nextReturnNo: 1,
    nextPurchaseNo: 1,
    nextVoucherNo: 1,
    updatedAt: t1,
  });
  await assertSucceeds(finalizeBatch.commit());
});

test("Registration profile fields (ownerName, email, phone) are validated on settings and licenses", async () => {
  const userDb = testEnv.authenticatedContext("reg_user_1").firestore();
  const t0 = pastTs(10000);
  const t1 = pastTs(1000);
  const sevenDaysMs = 7 * 86400000;

  await assertSucceeds(
    userDb.collection("users").doc("reg_user_1").collection("settings").doc("shop").set({
      ...sampleSettings("reg_user_1", t0),
      shopName: "سوبر ماركت الأقصى",
      ownerName: "أحمد محمد",
      phone: "+972599112233",
      email: "aqsa@example.com",
    }),
  );

  await assertFails(
    userDb.collection("users").doc("reg_user_1").collection("settings").doc("shop").update({
      ownerName: "x".repeat(81),
      updatedAt: t1,
    }),
  );

  await assertSucceeds(
    userDb.collection("licenses").doc("reg_user_1").set({
      userId: "reg_user_1",
      email: "aqsa@example.com",
      shopName: "سوبر ماركت الأقصى",
      ownerName: "أحمد محمد",
      phone: "+972599112233",
      deviceId: "GZ-1234-ABCD",
      status: "trial",
      plan: "trial",
      expiresAtMillis: Date.now() + sevenDaysMs,
      redeemedCodeHash: "",
      note: "",
      createdAt: t0,
      updatedAt: t0,
    }),
  );

  await assertSucceeds(
    userDb.collection("licenses").doc("reg_user_1").update({
      shopName: "سوبر ماركت النور",
      ownerName: "محمود أحمد",
      phone: "+972567000111",
      email: "noor@example.com",
      updatedAt: t1,
    }),
  );

  await assertFails(
    userDb.collection("licenses").doc("reg_user_1").update({
      phone: "9".repeat(31),
      updatedAt: t1,
    }),
  );
});




