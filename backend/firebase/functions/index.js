"use strict";
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getDatabase } = require("firebase-admin/database");
initializeApp();
const options = { region: "us-central1", enforceAppCheck: true, maxInstances: 5, timeoutSeconds: 15 };
const LIMITS = { mobile: 2, tv: 1 };
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
function accountRef(request) {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in required.");
  return getDatabase().ref("deviceRegistrations").child(request.auth.uid);
}
function idFrom(request) {
  const id = request.data?.id;
  if (typeof id !== "string" || !uuidPattern.test(id)) throw new HttpsError("invalid-argument", "Invalid installation ID.");
  return id;
}
exports.registerDevice = onCall(options, async request => {
  const ref = accountRef(request);
  const id = idFrom(request);
  const { kind, label, version } = request.data;
  if (typeof kind !== "string" || !Object.hasOwn(LIMITS, kind) || typeof label !== "string" || label.length > 80 ||
      typeof version !== "string" || version.length > 32) {
    throw new HttpsError("invalid-argument", "Invalid device description.");
  }
  const now = Date.now();
  const result = await ref.transaction(existing => {
    const devices = existing || {};
    const previous = devices[id];
    // A registration cannot switch category to bypass its original slot.
    if (previous && previous.kind !== kind) return;
    if (!previous && Object.values(devices).filter(d => d.kind === kind).length >= LIMITS[kind]) return;
    if (previous && now - previous.lastSeen < 6 * 60 * 60 * 1000 && previous.version === version && previous.label === label) return devices;
    devices[id] = { kind, label, version, registeredAt: previous?.registeredAt || now, lastSeen: now };
    return devices;
  });
  if (!result.committed) throw new HttpsError("resource-exhausted", "Registration limit reached or category mismatch.");
  return { registered: true };
});
exports.listDevices = onCall(options, async request => {
  const snapshot = await accountRef(request).get();
  return { devices: Object.entries(snapshot.val() || {}).map(([id, d]) => ({
    id, kind: d.kind, label: d.label, version: d.version, lastSeen: d.lastSeen
  })) };
});
exports.removeDevice = onCall(options, async request => {
  const id = idFrom(request);
  await accountRef(request).child(id).remove();
  return { removed: true };
});

Object.assign(exports, require("./pairing"));

Object.assign(exports, require("./admin"));

Object.assign(exports, require("./statistics"));
