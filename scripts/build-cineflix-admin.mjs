import { readFile, writeFile, mkdir, copyFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";

const root = fileURLToPath(new URL("../", import.meta.url));
const src = path.join(root, "backend/firebase/admin-web");
const out = path.join(root, "backend/firebase/admin-dist");
const project = process.env.CINEFLIX_CS_PROJECT_ID || "";
const raw = process.env.CINEFLIX_WEB_CONFIG_JSON || "";
const siteKey = process.env.CINEFLIX_RECAPTCHA_SITE_KEY || "";
let config;
try {
  if (!/^[a-z][a-z0-9-]{4,28}[a-z0-9]$/.test(project) || !raw || !siteKey) throw new Error();
  const input = JSON.parse(raw);
  if (input.projectId !== project || typeof input.appId !== "string" || !input.appId.includes(":web:")) throw new Error();
  if (typeof input.apiKey !== "string" || !input.apiKey || typeof input.authDomain !== "string" || !input.authDomain) throw new Error();
  // Only documented public client fields may reach the browser.
  config = Object.fromEntries(["apiKey","authDomain","projectId","appId","messagingSenderId","storageBucket","databaseURL"]
    .filter(key => typeof input[key] === "string").map(key => [key, input[key]]));
} catch {
  throw new Error("Missing or invalid NEW CineFlix Firebase web app configuration.");
}
await mkdir(out, { recursive: true });
for (const name of ["index.html", "style.css", "app.js", "_headers"]) {
  await copyFile(path.join(src, name), path.join(out, name));
}
await writeFile(path.join(out, "config.js"), "export const firebaseConfig = " + JSON.stringify(config) + ";\nexport const recaptchaSiteKey = " + JSON.stringify(siteKey) + ";\n");
console.log("CineFlix admin assets prepared in backend/firebase/admin-dist.");
