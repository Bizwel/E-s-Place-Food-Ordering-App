const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cust_1";
const BOB_UID = "bob_cust_2";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "idowu.adewoye@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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

test("Unauthenticated requests are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("menu_items").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("financial_config").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      email: "unauth@example.com",
      role: "CUSTOMER",
      active: true,
      loyaltyPoints: 0,
      loyaltyTier: "BRONZE",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing with email_verified=false cannot access admin operations", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(spoofDb.collection("financial_config").get());
  await assertFails(
    spoofDb.collection("categories").doc("cat_spoof").set({
      name: "Spoof",
      sortOrder: 1,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Customer registration succeeds with CUSTOMER role and rejects self-elevation or ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Adeyemi",
      email: "alice@example.com",
      phone: "+2348012345678",
      defaultAddress: "14 Victoria Island, Lagos",
      role: "CUSTOMER",
      assignedBranchId: "",
      active: true,
      loyaltyPoints: 100,
      loyaltyTier: "BRONZE",
      favoriteItemIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-elevation to SUPER_ADMIN
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb.collection("users").doc("alice_other").set({
      id: "alice_other",
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "CUSTOMER",
      active: true,
      loyaltyPoints: 0,
      loyaltyTier: "BRONZE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice profile, cart, or orders", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "CUSTOMER",
      active: true,
      loyaltyPoints: 50,
      loyaltyTier: "BRONZE",
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("cart").doc("cart_1").set({
      userId: ALICE_UID,
      menuItemId: "item_jollof",
      name: "Party Jollof",
      unitPriceKobo: 450000,
      quantity: 2,
      branchId: "branch_vi",
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.collection("orders").doc("ord_1").set({
      orderReference: "RT-2026-0001",
      userId: ALICE_UID,
      customerName: "Alice",
      branchId: "branch_vi",
      orderType: "DELIVERY",
      items: [{ menuItemId: "item_jollof", name: "Party Jollof", quantity: 2, unitPriceKobo: 450000 }],
      subtotalKobo: 900000,
      discountKobo: 0,
      deliveryFeeKobo: 150000,
      serviceChargeKobo: 45000,
      taxKobo: 67500,
      totalKobo: 1162500,
      paymentMethod: "CARD",
      paymentStatus: "CONFIRMED",
      status: "PREPARING",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("orders").get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
});

test("Customer order creation, partial update, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_alice_1").set({
      orderReference: "RT-2026-1001",
      userId: ALICE_UID,
      customerName: "Alice Adeyemi",
      customerPhone: "+2348012345678",
      customerEmail: "alice@example.com",
      branchId: "branch_vi",
      branchName: "Victoria Island Flagship",
      orderType: "DINE_IN",
      tableNumber: "T04",
      deliveryAddress: "",
      deliveryInstructions: "No onions",
      preferredTime: "ASAP",
      items: [
        {
          menuItemId: "item_jollof",
          name: "Smoky Party Jollof",
          quantity: 1,
          unitPriceKobo: 550000,
          customizationSummary: "Regular | Grilled Chicken",
        },
      ],
      subtotalKobo: 550000,
      discountKobo: 0,
      deliveryFeeKobo: 0,
      serviceChargeKobo: 27500,
      taxKobo: 41250,
      totalKobo: 618750,
      promoCode: "",
      paymentMethod: "PAYSTACK_CARD",
      paymentGateway: "PAYSTACK",
      paymentStatus: "CONFIRMED",
      paymentReference: "PSK_REF_9981",
      status: "ORDER_RECEIVED",
      assignedDriverName: "",
      cancelReason: "",
      billRequested: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer can request bill on active dine-in order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_alice_1").update({
      billRequested: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("orders").doc("ord_alice_future").set({
      orderReference: "RT-2026-1002",
      userId: ALICE_UID,
      customerName: "Alice",
      branchId: "branch_vi",
      orderType: "PICKUP",
      items: [{ menuItemId: "item_jollof", name: "Jollof", quantity: 1, unitPriceKobo: 550000 }],
      subtotalKobo: 550000,
      discountKobo: 0,
      deliveryFeeKobo: 0,
      serviceChargeKobo: 0,
      taxKobo: 0,
      totalKobo: 550000,
      paymentMethod: "CASH",
      paymentStatus: "PENDING",
      status: "ORDER_RECEIVED",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Bootstrap admin manages financial config, menus, inventory, and immutable audit logs", async () => {
  const admDb = adminContext().firestore();
  const custDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Customer cannot read/write financial config or inventory
  await assertFails(custDb.collection("financial_config").get());
  await assertFails(custDb.collection("inventory").get());
  await assertFails(
    custDb.collection("menu_items").doc("dish_1").set({
      name: "Hack Dish",
      categoryId: "cat_rice",
      regularPriceKobo: 100,
      available: true,
      stockCount: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can write financial config, menu items, and audit logs
  await assertSucceeds(
    admDb.collection("financial_config").doc("gw_paystack").set({
      configType: "GATEWAY",
      providerName: "Paystack",
      currency: "NGN",
      enabled: true,
      sandboxMode: true,
      publicKeyPreview: "pk_test_****92a1",
      supportedMethods: ["CARD", "BANK_TRANSFER", "USSD"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admDb.collection("audit_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      actorRole: "SUPER_ADMIN",
      action: "UPDATE_GATEWAY",
      targetCollection: "financial_config",
      targetId: "gw_paystack",
      summary: "Enabled Paystack gateway in test mode",
      createdAt: now,
    })
  );

  // Audit logs are immutable even for admin
  await assertFails(admDb.collection("audit_logs").doc("log_1").update({ summary: "Altered" }));
  await assertFails(admDb.collection("audit_logs").doc("log_1").delete());

  // Admin can update app name and logo in system_settings; customer cannot
  await assertSucceeds(
    admDb.collection("system_settings").doc("global_config").set({
      restaurantName: "E's Place",
      logoKey: "grill",
      logoUrl: "https://example.com/logo.png",
      tagline: "Luxury Grill & Dining",
      currency: "NGN",
      taxRatePercent: 7.5,
      serviceChargePercent: 5.0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    custDb.collection("system_settings").doc("global_config").set({
      restaurantName: "Hacked Name",
      currency: "NGN",
      taxRatePercent: 7.5,
      serviceChargePercent: 5.0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Default admin idowu.adewoye1@gmail.com can access admin panel, create any user, and invited users claim assigned role", async () => {
  const adm2Db = testEnv.authenticatedContext("admin_owner_2", {
    email: "idowu.adewoye1@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Secondary default admin can list users, financial_config, and create a role_invite + user profile
  await assertSucceeds(adm2Db.collection("users").get());
  await assertSucceeds(adm2Db.collection("financial_config").get());

  await assertSucceeds(
    adm2Db.collection("role_invites").doc("new_admin_example_com").set({
      email: "new.admin@example.com",
      displayName: "New Super Admin",
      phone: "+2348000000001",
      role: "SUPER_ADMIN",
      assignedBranchId: "branch_vi",
      active: true,
      createdByUid: "admin_owner_2",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adm2Db.collection("users").doc("usr_pre_1").set({
      userId: "usr_pre_1",
      displayName: "Guest Customer",
      email: "guest.customer@example.com",
      phone: "+2348000000002",
      defaultAddress: "",
      role: "CUSTOMER",
      assignedBranchId: "branch_vi",
      active: true,
      loyaltyPoints: 0,
      loyaltyTier: "BRONZE",
      favoriteItemIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Uninvited customer cannot read another user's role_invite or self-elevate
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(bobDb.collection("role_invites").doc("new_admin_example_com").get());
  await assertSucceeds(bobDb.collection("role_invites").doc("bob_example_com").get());
  await assertFails(
    bobDb.collection("admins").doc(BOB_UID).set({
      email: "bob@example.com",
      createdAt: now,
    })
  );

  // Invited user can read their own invite, create their SUPER_ADMIN profile, and claim /admins/{uid}
  const newAdminDb = testEnv.authenticatedContext("new_admin_uid", {
    email: "new.admin@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(newAdminDb.collection("role_invites").doc("new_admin_example_com").get());
  await assertSucceeds(
    newAdminDb.collection("users").doc("new_admin_uid").set({
      userId: "new_admin_uid",
      displayName: "New Super Admin",
      email: "new.admin@example.com",
      phone: "+2348000000001",
      defaultAddress: "",
      role: "SUPER_ADMIN",
      assignedBranchId: "branch_vi",
      active: true,
      loyaltyPoints: 150,
      loyaltyTier: "BRONZE",
      favoriteItemIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    newAdminDb.collection("admins").doc("new_admin_uid").set({
      email: "new.admin@example.com",
      role: "SUPER_ADMIN",
      createdAt: now,
    })
  );
  await assertSucceeds(newAdminDb.collection("users").get());
});

