import { initializeApp } from "https://www.gstatic.com/firebasejs/12.0.0/firebase-app.js";
import { getAuth, inMemoryPersistence, setPersistence, signInWithEmailAndPassword, signOut, onAuthStateChanged } from "https://www.gstatic.com/firebasejs/12.0.0/firebase-auth.js";
import { initializeAppCheck, ReCaptchaV3Provider } from "https://www.gstatic.com/firebasejs/12.0.0/firebase-app-check.js";
import { getFunctions, httpsCallable } from "https://www.gstatic.com/firebasejs/12.0.0/firebase-functions.js";
const $ = id => document.getElementById(id);
const status = s => { $("status").textContent = s; };
let auth, functions, session = 0, revision = null, pageToken = null;
const call = async (name, data = {}) => (await httpsCallable(functions, name)(data)).data;
const report = error => status(error?.message || "Request failed.");
const action = (id, fn) => $(id).addEventListener("click", async () => {
  const el = $(id); el.disabled = true;
  try { await fn(); } catch (e) { report(e); } finally { el.disabled = id === "save" ? revision === null : id === "next" ? !pageToken : false; }
});
function fill(d) {
  revision = d.revision;
  $("minimum").value = d.minimumVersionCode;
  $("devicesEnabled").checked = d.devicesEnabled;
  $("guestLoginEnabled").checked = d.guestLoginEnabled;
  $("statisticsEnabled").checked = d.statisticsEnabled;
  $("repositories").value = d.recommendedRepositories.join("\n");
  $("noticeEnabled").checked = d.notice.enabled;
  $("noticeId").value = d.notice.id;
  $("noticeMessage").value = d.notice.message;
  $("maintenanceEnabled").checked = d.maintenance.enabled;
  $("maintenanceMessage").value = d.maintenance.message;
  $("save").disabled = false;
}
async function loadConfig() {
  const current = session;
  revision = null; $("save").disabled = true;
  const data = await call("adminGetConfig");
  if (session !== current) return;
  fill(data); status("Online configuration loaded.");
}
function td(row, value) { const el = document.createElement("td"); el.textContent = value; row.append(el); return el; }
function btn(cell, title, fn) {
  const el = document.createElement("button"); el.type = "button"; el.textContent = title;
  el.addEventListener("click", async () => { el.disabled = true; try { await fn(); } catch (e) { report(e); } finally { el.disabled = false; } }); cell.append(el); return el;
}
async function loadDevices(user) {
  const current = session;
  const d = await call("adminListUserDevices", { uid: user.uid });
  if (session !== current) return;
  $("devicePanel").hidden = false; $("deviceAccount").textContent = user.email || user.uid;
  $("devices").replaceChildren();
  if (!d.devices.length) $("devices").textContent = "No registered devices.";
  for (const item of d.devices) {
    const p = document.createElement("p");
    p.textContent = [item.label, item.kind, item.version, item.lastSeen ? new Date(item.lastSeen).toLocaleString() : ""].filter(Boolean).join(" · ");
    $("devices").append(p);
  }
}
async function loadUsers(token = null) {
  const current = session; const d = await call("adminListUsers", { pageToken: token });
  if (session !== current) return;
  pageToken = d.nextPageToken; $("next").disabled = !pageToken; $("users").replaceChildren();
  for (const user of d.users) {
    const row = document.createElement("tr");
    const account = td(row, user.email || "No email");
    const uid = document.createElement("small"); uid.textContent = user.uid; account.append(uid);
    const state = td(row, user.admin ? "Admin" : user.disabled ? "Disabled" : "Enabled");
    td(row, user.lastSignIn || "—"); const actions = td(row, "");
    btn(actions, "Devices", () => loadDevices(user));
    if (!user.admin) {
      const toggle = btn(actions, user.disabled ? "Enable" : "Disable", async () => {
        if (!confirm((user.disabled ? "Enable " : "Disable ") + (user.email || user.uid) + "?")) return;
        const result = await call("adminSetUserDisabled", { uid: user.uid, disabled: !user.disabled });
        if (session !== current) return;
        user.disabled = result.disabled; state.textContent = user.disabled ? "Disabled" : "Enabled";
        toggle.textContent = user.disabled ? "Enable" : "Disable"; status("Account status saved.");
      });
    }
    $("users").append(row);
  }
  status(d.users.length + " accounts loaded on this page.");
}
try {
  const { firebaseConfig, recaptchaSiteKey } = await import("./config.js");
  if (!firebaseConfig.projectId || !firebaseConfig.apiKey || !recaptchaSiteKey) throw new Error("Configure config.js for the independent Firebase project first.");
  const app = initializeApp(firebaseConfig);
  initializeAppCheck(app, { provider: new ReCaptchaV3Provider(recaptchaSiteKey), isTokenAutoRefreshEnabled: true });
  auth = getAuth(app); await setPersistence(auth, inMemoryPersistence);
  functions = getFunctions(app, "us-central1");
  $("loginForm").addEventListener("submit", async e => {
    e.preventDefault(); const submit = e.submitter; if (submit) submit.disabled = true;
    try { await signInWithEmailAndPassword(auth, $("email").value.trim(), $("password").value); }
    catch (err) { report(err); }
    finally { $("password").value = ""; if (submit) submit.disabled = false; }
  });
  $("logout").addEventListener("click", () => signOut(auth).catch(report));
  onAuthStateChanged(auth, async user => {
    const current = ++session; revision = null; pageToken = null;
    $("dashboard").hidden = true; $("devicePanel").hidden = true; $("users").replaceChildren();
    $("devices").replaceChildren(); $("save").disabled = true; $("next").disabled = true;
    $("totalInstalls").textContent = $("activeAccounts").textContent = "—";
    $("login").hidden = !!user; $("logout").hidden = !user;
    if (!user) { status("Sign in with your administrator account."); return; }
    try {
      const token = await user.getIdTokenResult(true);
      if (session !== current) return;
      if (token.claims.cineflixAdmin !== true || token.claims.email_verified !== true) throw new Error("Verified administrator access required.");
      await loadConfig();
      if (session !== current) return;
      $("account").textContent = user.email || ""; $("dashboard").hidden = false;
    } catch (e) { if (session === current) { await signOut(auth); report(e); } }
  });
  action("statsReload", async () => {
    const current = session;
    const d = await call("adminGetStatistics");
    if (current !== session) return;
    $("totalInstalls").textContent = d.reportedInstallations.toLocaleString();
    $("activeAccounts").textContent = d.activeAccountsToday.toLocaleString();
    $("statsDay").textContent = "UTC date: " + d.day + " · Reported installations and unique authenticated accounts.";
  });
  action("reload", loadConfig);
  action("usersReload", () => loadUsers());
  action("next", () => loadUsers(pageToken));
  $("configForm").addEventListener("submit", async e => {
    e.preventDefault(); if (revision === null) return;
    const current = session; $("save").disabled = true;
    try {
      const data = { revision, minimumVersionCode: $("minimum").valueAsNumber, devicesEnabled: $("devicesEnabled").checked,
        guestLoginEnabled: $("guestLoginEnabled").checked, statisticsEnabled: $("statisticsEnabled").checked,
        recommendedRepositories: $("repositories").value.split(/\r?\n/).map(v => v.trim()).filter(Boolean),
        notice: { enabled: $("noticeEnabled").checked, id: $("noticeId").value, message: $("noticeMessage").value },
        maintenance: { enabled: $("maintenanceEnabled").checked, message: $("maintenanceMessage").value } };
      if (!confirm("Save these settings to the online configuration?")) return;
      const saved = await call("adminSaveConfig", data);
      if (session === current) { fill(saved); status("Online settings saved. Updated clients read them at startup."); }
    } catch (err) { report(err); } finally { $("save").disabled = revision === null; }
  });
} catch (e) { $("loginForm").querySelector("button").disabled = true; report(e); }
