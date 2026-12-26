"use strict";
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getDatabase } = require("firebase-admin/database");
const { createHash } = require("node:crypto");
const options = { region: "us-central1", enforceAppCheck: true, maxInstances: 5, timeoutSeconds: 15 };
const hash = v => createHash("sha256").update(v).digest("hex");
exports.reportAppOpen = onCall(options, async request => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in required.");
  const id = request.data?.installationId;
  if (typeof id !== "string" || !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(id)) {
    throw new HttpsError("invalid-argument", "Invalid installation.");
  }
  if ((await getDatabase().ref("publicConfig/statisticsEnabled").get()).val() !== true) {
    return { accepted: false };
  }
  const day = new Date().toISOString().slice(0, 10);
  const db = getFirestore();
  const install = db.collection("cineflixInstallations").doc(hash(id));
  const account = db.collection("cineflixActiveAccounts").doc(hash(request.auth.uid));
  await db.runTransaction(async tx => {
    const [i, a] = await Promise.all([tx.get(install), tx.get(account)]);
    if (!i.exists || (i.get("lastDay") || "") < day) tx.set(install, { lastDay: day, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
    if (!a.exists || (a.get("lastDay") || "") < day) tx.set(account, { lastDay: day, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
  });
  return { accepted: true, day };
});
