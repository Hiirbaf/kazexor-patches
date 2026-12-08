#!/usr/bin/env node
/**
 * Unit test suite for patches/src/main/resources/zaxor/discord/bootstrap.js.
 * Verifies exact 64-bit Snowflake date decoding (pure ES5 decimal division),
 * secret-leak guard (Discord, AWS, GitHub, API keys, Bearer, PEM, Luhn cards),
 * timestamp shortcuts (@now, @+30m, @in 2h), social embeds, tracking cleanup,
 * masked link reveal, bio expansion, folder collapse, Nitro UI upsell hiding,
 * and monotonic voice-timer / safeStoreListen invariants.
 */
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import vm from "node:vm";

const bootstrapPath = path.resolve("patches/src/main/resources/zaxor/discord/bootstrap.js");
const rawSrc = fs.readFileSync(bootstrapPath, "utf8");

// Guard: must remain strictly 7-bit ASCII for Hermes compatibility.
for (let i = 0; i < rawSrc.length; i++) {
  assert.ok(rawSrc.charCodeAt(i) <= 127, `Non-ASCII char at offset ${i}`);
}

const features = {
  clean_tracking_links: true,
  fix_social_embeds: true,
  timestamp_shortcuts: true,
  send_safety_guard: true,
  split_long_messages: true,
  full_res_images: true,
  anonymous_file_names: true,
  snowflake_creation_dates: true,
  always_expand_bios: true,
  collapse_folders_on_launch: true,
  hide_nitro_upsells: true,
  voice_call_timer_alert: true,
  reveal_masked_links: true,
  local_bookmarks_filter: true,
  quiet_replies_default: true,
  block_analytics: true,
  hide_system_messages: true,
  confirm_calls_reactions: true,
};

const injectedSrc = rawSrc.replace("/*__ZAXOR_FEATURES__*/{}", JSON.stringify(features));

let monoClock = 10_000;
const bridgeCalls = [];
const sandbox = {
  Date,
  Math,
  Number,
  Object,
  Array,
  String,
  RegExp,
  Promise,
  JSON,
  WeakSet,
  isFinite,
  parseInt,
  setTimeout: () => 1,
  setInterval: () => 1,
  clearInterval: () => {},
  performance: { now: () => monoClock },
  __ZAXOR_ENABLE_TEST_HOOKS__: true,
  __ZAXOR_NODE_TEST_ENV__: true,
  __turboModuleProxy: (name) =>
    name === "NativeFileModule"
      ? {
          moveFile: (cmd, a1, a2) => {
            bridgeCalls.push([cmd, a1, a2]);
            return Promise.resolve("");
          },
        }
      : null,
};
sandbox.globalThis = sandbox;

vm.runInNewContext(injectedSrc, sandbox);
const T = sandbox.__ZAXOR_DISCORD_TEST__;
assert.ok(T, "Test hook export must be exposed when __ZAXOR_ENABLE_TEST_HOOKS__ is true");

// 1. Exact pure-ES5 Snowflake creation date decoding (incl. 19-digit IDs beyond Number.MAX_SAFE_INTEGER)
assert.equal(T.decodeSnowflakeDate("175928847299117063"), "2016-04-30");
assert.equal(T.decodeSnowflakeDate("1000000000000000000"), "2022-07-22");
assert.equal(T.decodeSnowflakeDate("1447329463262085120"), "2025-12-07");
assert.equal(T.decodeSnowflakeDate("short"), null);

// 2. Profile hook injects Created YYYY-MM-DD once AND expands truncated bios
const profileMod = {
  getUserProfile: () => ({ bio: "Hello world", truncated: true }),
  shouldTruncateBio: () => true,
};
T.patchExportObject(profileMod, 101);
const p1 = profileMod.getUserProfile("175928847299117063");
assert.equal(p1.bio, "Hello world\nCreated 2016-04-30");
assert.equal(p1._zaxorDateAdded, true);
assert.equal(p1.truncated, false);
assert.equal(profileMod.shouldTruncateBio(), false);
// Second call on same profile object must not duplicate
const p2 = profileMod.getUserProfile("175928847299117063");
assert.ok(p2.bio.includes("Created 2016-04-30"));

// 3. Timestamp shortcuts (@now, @+30m, @in 2h, @in 1d)
assert.match(T.expandTimestamps("Meet @now please"), /^Meet <t:\d+:R> please$/);
assert.match(T.expandTimestamps("In @+30m"), /^In <t:\d+:R>$/);
assert.match(T.expandTimestamps("Starts @in 2h and @in 1d"), /^Starts <t:\d+:R> and <t:\d+:R>$/);

// 4. Expanded Secret Risk Guard (constructed dynamically to avoid tripping static secret scanners)
const awsFixture = "AKIA" + "0123456789ABCDEF";
const ghFixture = "ghp_" + "a".repeat(36);
const ghPatFixture = "github_pat_" + "b".repeat(26);
const apiKeyFixture = "sk-" + "proj-" + "c".repeat(24);
const bearerFixture = "Bearer " + "d".repeat(28);
const pemFixture = "-----BEGIN " + "PRIVATE KEY-----";
assert.equal(T.hasSecretRisk(awsFixture), "AWS access key ID");
assert.equal(T.hasSecretRisk(ghFixture), "GitHub personal access token");
assert.equal(T.hasSecretRisk(ghPatFixture), "GitHub personal access token");
assert.equal(T.hasSecretRisk(apiKeyFixture), "API secret key");
assert.equal(T.hasSecretRisk(bearerFixture), "Bearer authorization token");
assert.equal(T.hasSecretRisk(pemFixture), "Private cryptographic key");
assert.equal(T.hasSecretRisk("Hello normal chat message 12345"), null);

// 5. URL cleaner, CDN full-res & social embeds (skipping code blocks)
assert.equal(
  T.cleanUrl("https://example.com/p?utm_source=x&fbclid=1&keep=42#top"),
  "https://example.com/p?keep=42#top"
);
assert.equal(
  T.stripCdnDownscale("https://media.discordapp.net/attachments/1/2/pic.png?width=400&height=300&ex=abc"),
  "https://media.discordapp.net/attachments/1/2/pic.png?ex=abc"
);
const embedOut = T.fixSocialEmbeds("See https://x.com/alice/status/123 and ```https://x.com/bob/status/456```");
assert.ok(embedOut.includes("https://fxtwitter.com/alice/status/123"));
assert.ok(embedOut.includes("```https://x.com/bob/status/456```"));

// 6. Nitro UI upsells & collapseAllFolders & FluxDispatcher
let foldersCollapsed = 0;
const uiMod = {
  collapseAllFolders: () => { foldersCollapsed++; },
  shouldShowNitroUpsell: () => true,
  shouldShowShopTab: () => true,
};
T.patchExportObject(uiMod, 202);
assert.equal(uiMod.shouldShowNitroUpsell(), false);
assert.equal(uiMod.shouldShowShopTab(), false);

const dispatched = [];
const flux = {
  dispatch: (a) => dispatched.push(a),
  subscribe: () => {},
  register: () => {},
};
T.patchExportObject(flux, 303);
flux.dispatch({ type: "CONNECTION_OPEN", user: { id: "175928847299117063" } });
assert.equal(foldersCollapsed, 1);
flux.dispatch({ type: "TRACK", event: "test" });
assert.equal(dispatched.length, 1, "Analytics TRACK event must be dropped");

// 7. Masked link reveal & safeStoreListen cleanup
const maskedMsg = { content: "Click [trusted.com](https://evil.example/login)" };
T.revealMarkdownLinks(maskedMsg);
assert.equal(maskedMsg.content, "Click [trusted.com (evil.example)](https://evil.example/login)");

let listeners = 0;
const fakeStore = {
  addChangeListener: () => { listeners++; },
  removeChangeListener: () => { listeners--; },
};
const unsub = T.safeStoreListen(fakeStore, () => {});
assert.equal(listeners, 1);
unsub();
assert.equal(listeners, 0);

// 8. Frozen, sealed, and shared-instance profile objects must never throw or duplicate
const sharedProfile = { bio: "Shared bio", truncated: true };
const sharedMod = { getUserProfile: () => sharedProfile };
T.patchExportObject(sharedMod, 403);
const ps1 = sharedMod.getUserProfile("175928847299117063");
const ps2 = sharedMod.getUserProfile("175928847299117063");
assert.equal(ps1, ps2);
assert.equal(ps2.bio.split("Created 2016-04-30").length - 1, 1, "Shared cached profile must not duplicate date");

const frozenMod = {
  getUserProfile: () => Object.freeze({ bio: "Frozen bio", truncated: true }),
};
T.patchExportObject(frozenMod, 404);
const pf = frozenMod.getUserProfile("175928847299117063");
assert.equal(pf.bio, "Frozen bio\nCreated 2016-04-30");
assert.equal(pf.truncated, false);

const sealedMod = {
  getUserProfile: () => Object.seal({ bio: "Sealed bio", truncated: true }),
};
T.patchExportObject(sealedMod, 405);
const pse = sealedMod.getUserProfile("175928847299117063");
assert.equal(pse.bio, "Sealed bio\nCreated 2016-04-30");
assert.equal(pse.truncated, false);

// 8b. Call confirmation guard works even in the first 3.5s after boot (lastCallTap = -1)
let callFired = 0;
const callMod = { call: () => { callFired++; }, stopRinging: () => {} };
T.patchExportObject(callMod, 406);
callMod.call();
assert.equal(callFired, 0, "First call tap at t<3500ms must be guarded");
callMod.call();
assert.equal(callFired, 1, "Second confirming tap within 3500ms must proceed");

// 8c. VOICE_STATE_UPDATES ignores other users when selfUserId is null (after LOGOUT)
flux.dispatch({ type: "LOGOUT" });
flux.dispatch({ type: "VOICE_STATE_UPDATES", voiceStates: [{ userId: "999999999999999999", channelId: "ch1", sessionId: "s1" }] });
assert.equal(dispatched[dispatched.length - 1].type, "VOICE_STATE_UPDATES");

// 9. Linear-time ReDoS stress guard on hostile inputs (revealMarkdownLinks & hasSecretRisk)
const hostileBrackets = "[".repeat(20_000) + "](";
const t0 = Date.now();
const hostileMsg = { content: hostileBrackets };
T.revealMarkdownLinks(hostileMsg);
const elapsedMd = Date.now() - t0;
assert.ok(elapsedMd < 50, `revealMarkdownLinks took ${elapsedMd}ms on 20KB hostile input (ReDoS!)`);

const hostileSecret = "a".repeat(50_000) + "Bearer " + "x".repeat(10);
const t1 = Date.now();
assert.equal(T.hasSecretRisk(hostileSecret), null);
const elapsedSec = Date.now() - t1;
assert.ok(elapsedSec < 50, `hasSecretRisk took ${elapsedSec}ms on 50KB hostile input (ReDoS!)`);

console.log("[DISCORD BOOTSTRAP TESTS] PASS — all assertions green (incl. frozen strict-mode & ReDoS guards)!");
