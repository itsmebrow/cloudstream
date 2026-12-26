"use strict";
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { getAuth } = require("firebase-admin/auth");
const { getDatabase } = require("firebase-admin/database");

const options = { region: "us-central1", enforceAppCheck: true, maxInstances: 3, timeoutSeconds: 25 };
async function requireAdmin(request) {
  if (!request.auth || request.auth.token.cineflixAdmin !== true ||
      request.auth.token.email_verified !== true) {
    throw new HttpsError("permission-denied", "Verified admin required.");
  }
  const user = await getAuth().getUser(request.auth.uid);
  if (user.disabled || !user.emailVerified || user.customClaims?.cineflixAdmin !== true ||
      request.auth.token.auth_time * 1000 < Date.parse(user.tokensValidAfterTime || 0)) {
    throw new HttpsError("permission-denied", "Admin session no longer valid.");
  }
  return user.uid;
}
const configRef = () => getDatabase().ref("publicConfig");
const textOk = (v, max) => typeof v === "string" && v.length <= max;
const revisionOf = value => Number.isSafeInteger(value?.revision) && value.revision >= 0 ? value.revision : 0;
function configView(value) {
  return {
    revision: revisionOf(value),
    minimumVersionCode: Number.isSafeInteger(value?.minimumVersionCode) ? value.minimumVersionCode : 0,
    devicesEnabled: value?.devicesEnabled === true,
    notice: { enabled: value?.notice?.enabled === true, id: value?.notice?.id || "", message: value?.notice?.message || "" },
    maintenance: { enabled: value?.maintenance?.enabled === true, message: value?.maintenance?.message || "" },
  };
}
exports.adminGetConfig = onCall(options, async request => {
  await requireAdmin(request);
  return configView((await configRef().get()).val());
});
exports.adminSaveConfig = onCall(options, async request => {
  const uid = await requireAdmin(request);
  const d = request.data;
  if (!d || !Number.isSafeInteger(d.revision) || d.revision < 0 ||
      !Number.isSafeInteger(d.minimumVersionCode) || d.minimumVersionCode < 0 || d.minimumVersionCode > 2100000000 ||
      typeof d.devicesEnabled !== "boolean" || typeof d.notice?.enabled !== "boolean" ||
      !textOk(d.notice?.id, 100) || !textOk(d.notice?.message, 2000) ||
      (d.notice.enabled && (!d.notice.id.trim() || !d.notice.message.trim())) ||
      typeof d.maintenance?.enabled !== "boolean" || !textOk(d.maintenance?.message, 500)) {
    throw new HttpsError("invalid-argument", "Invalid configuration.");
  }
  const now = Date.now();
  const result = await configRef().transaction(old => {
    if (revisionOf(old) !== d.revision) return;
    return { ...(old || {}), revision: d.revision + 1,
      minimumVersionCode: d.minimumVersionCode, devicesEnabled: d.devicesEnabled,
      notice: { enabled: d.notice.enabled, id: d.notice.id.trim(), message: d.notice.message.trim() },
      maintenance: { enabled: d.maintenance.enabled, message: d.maintenance.message.trim() },
      updatedAt: now, updatedBy: uid };
  });
  if (!result.committed) throw new HttpsError("aborted", "Configuration changed. Reload and retry.");
  return configView(result.snapshot.val());
});
const userView = user => ({ uid: user.uid, email: user.email || "", disabled: user.disabled,
  admin: user.customClaims?.cineflixAdmin === true, verified: user.emailVerified,
  createdAt: user.metadata.creationTime || "", lastSignIn: user.metadata.lastSignInTime || "" });
function requestedUid(request) {
  const uid = request.data?.uid;
  if (typeof uid !== "string" || !uid.length || uid.length > 128 || /[.#$\[\]/\u0000-\u001f\u007f]/.test(uid)) {
    throw new HttpsError("invalid-argument", "Invalid user ID.");
  }
  return uid;
}
exports.adminListUsers = onCall(options, async request => {
  await requireAdmin(request);
  const page = request.data?.pageToken;
  if (page != null && (typeof page !== "string" || page.length > 4096)) throw new HttpsError("invalid-argument", "Invalid page.");
  const result = await getAuth().listUsers(50, page || undefined);
  return { users: result.users.map(userView), nextPageToken: result.pageToken || null };
});
exports.adminSetUserDisabled = onCall(options, async request => {
  const actor = await requireAdmin(request);
  const uid = requestedUid(request);
  if (typeof request.data.disabled !== "boolean") throw new HttpsError("invalid-argument", "Invalid status.");
  const target = await getAuth().getUser(uid);
  if (uid === actor || target.customClaims?.cineflixAdmin === true) throw new HttpsError("permission-denied", "Admin accounts are protected.");
  const result = await getAuth().updateUser(uid, { disabled: request.data.disabled });
  if (result.disabled) await getAuth().revokeRefreshTokens(uid);
  return userView(result);
});
exports.adminListUserDevices = onCall(options, async request => {
  await requireAdmin(request);
  const uid = requestedUid(request);
  const snapshot = await getDatabase().ref("deviceRegistrations").child(uid).get();
  return { devices: Object.entries(snapshot.val() || {}).map(([id, d]) => ({
    id, kind: d.kind, label: d.label, version: d.version, lastSeen: d.lastSeen
  })) };
});
