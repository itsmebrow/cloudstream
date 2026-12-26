"use strict";
const crypto = require("node:crypto");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { getDatabase } = require("firebase-admin/database");
const { getAuth } = require("firebase-admin/auth");
const options = { region: "us-central1", enforceAppCheck: true, maxInstances: 5, timeoutSeconds: 20 };
const TTL = 300000;
const hash = value => crypto.createHash("sha256").update(value).digest("hex");
const codePattern = /^[0-9A-F]{12}$/;
const secretPattern = /^[a-f0-9]{64}$/;
const uuidPattern = /^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/;
function guard(request) {
  if (process.env.CINEFLIX_TV_PAIRING_ENABLED !== "true") throw new HttpsError("failed-precondition", "Pairing disabled.");
  if (!request.app?.appId) throw new HttpsError("unauthenticated", "App verification required.");
}
async function throttle(key, max) {
  const now = Date.now();
  const ref = getDatabase().ref("pairingRate").child(hash(key));
  const tx = await ref.transaction(old => {
    if (!old || now - old.start >= 60000) return { start: now, count: 1 };
    if (old.count >= max) return;
    return { start: old.start, count: old.count + 1 };
  });
  if (!tx.committed) throw new HttpsError("resource-exhausted", "Try again later.");
}
function codeRef(request) {
  const code = request.data?.code;
  if (typeof code !== "string" || !codePattern.test(code)) throw new HttpsError("invalid-argument", "Invalid pairing code.");
  return getDatabase().ref("tvPairings").child(hash(code));
}
async function verifiedUser(request) {
  if (!request.auth?.uid) throw new HttpsError("unauthenticated", "Sign in required.");
  const user = await getAuth().getUser(request.auth.uid);
  if (user.disabled || !user.emailVerified) throw new HttpsError("permission-denied", "Verified email required.");
  return user.uid;
}
function valid(record, now = Date.now()) {
  return record && typeof record.expiresAt === "number" && record.expiresAt > now;
}
function secretHash(request) {
  const secret = request.data?.secret;
  if (typeof secret !== "string" || !secretPattern.test(secret)) throw new HttpsError("invalid-argument", "Invalid pairing secret.");
  return hash(secret);
}
exports.createTvPairing = onCall(options, async request => {
  guard(request);
  await throttle("create:" + request.app.appId, 30);
  const { id, label, version } = request.data || {};
  if (typeof id !== "string" || !uuidPattern.test(id) || typeof label !== "string" || !label.trim() ||
      label.length > 80 || typeof version !== "string" || version.length > 32)
    throw new HttpsError("invalid-argument", "Invalid TV description.");
  const secret = crypto.randomBytes(32).toString("hex");
  for (let attempt = 0; attempt < 3; attempt++) {
    const code = crypto.randomBytes(6).toString("hex").toUpperCase();
    const now = Date.now();
    const ref = getDatabase().ref("tvPairings").child(hash(code));
    const tx = await ref.transaction(old => {
      if (valid(old, now)) return;
      return { id, label, version, secretHash: hash(secret), status: "pending",
        expiresAt: now + TTL, lastPoll: 0, polls: 0 };
    });
    if (tx.committed) return { code, secret, expiresAt: now + TTL };
  }
  throw new HttpsError("unavailable", "Could not create pairing.");
});
exports.previewTvPairing = onCall(options, async request => {
  guard(request);
  const uid = await verifiedUser(request);
  await throttle("preview:" + uid, 10);
  const record = (await codeRef(request).get()).val();
  if (!valid(record) || record.status !== "pending") throw new HttpsError("not-found", "Pairing not available.");
  return { label: record.label };
});
exports.approveTvPairing = onCall(options, async request => {
  guard(request);
  const uid = await verifiedUser(request);
  await throttle("approve:" + uid, 5);
  const tx = await codeRef(request).transaction(record => {
    if (!valid(record) || record.status !== "pending") return;
    return { ...record, uid, status: "approved" };
  });
  if (!tx.committed) throw new HttpsError("failed-precondition", "Pairing expired or already approved.");
  return { approved: true };
});
exports.pollTvPairing = onCall(options, async request => {
  guard(request);
  const ref = codeRef(request);
  const digest = secretHash(request);
  const now = Date.now();
  const tx = await ref.transaction(record => {
    if (!valid(record, now) || record.secretHash !== digest ||
        !["pending", "approved"].includes(record.status) || record.polls >= 65 ||
        now - record.lastPoll < 4000) return;
    return { ...record, lastPoll: now, polls: record.polls + 1,
      status: record.status === "approved" ? "consumed" : "pending" };
  });
  if (!tx.committed) throw new HttpsError("failed-precondition", "Pairing unavailable.");
  const record = tx.snapshot.val();
  if (record.status === "pending") return { status: "pending" };
  // Claim is irreversible. If token minting or quota reservation fails, start a new pairing.
  const user = await getAuth().getUser(record.uid);
  if (user.disabled || !user.emailVerified) throw new HttpsError("permission-denied", "Account unavailable.");
  const devices = getDatabase().ref("deviceRegistrations").child(record.uid);
  const reservation = await devices.transaction(old => {
    const rows = old || {};
    const prior = rows[record.id];
    if (prior && prior.kind !== "tv") return;
    if (!prior && Object.values(rows).filter(d => d.kind === "tv").length >= 1) return;
    rows[record.id] = { kind: "tv", label: record.label, version: record.version,
      registeredAt: prior?.registeredAt || now, lastSeen: now };
    return rows;
  });
  if (!reservation.committed) throw new HttpsError("resource-exhausted", "TV registration limit reached.");
  const token = await getAuth().createCustomToken(record.uid);
  return { status: "approved", token };
});
exports.cleanupTvPairing = onSchedule({ schedule: "every 60 minutes", region: "us-central1" }, async () => {
  if (process.env.CINEFLIX_TV_PAIRING_ENABLED !== "true") return;
  const snap = await getDatabase().ref("tvPairings").orderByChild("expiresAt").endAt(Date.now()).limitToFirst(2000).get();
  const jobs = [];
  snap.forEach(child => { jobs.push(child.ref.transaction(record => valid(record) ? undefined : null)); });
  await Promise.all(jobs);
});
