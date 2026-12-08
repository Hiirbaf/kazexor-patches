/* Zaxor Discord X0R Zero-Hardcoded-Metro-ID Hermes Runtime (Pure 7-bit ASCII, Fail-Open) */
(function (G) {
  "use strict";
  if (G.__ZAXOR_DISCORD_LOADED__) return;
  G.__ZAXOR_DISCORD_LOADED__ = true;

  var BUILD_FEATURES = /*__ZAXOR_FEATURES__*/{};
  var liveCfg = {
    paused: false,
    features: Object.create(null),
    keywords: []
  };
  for (var bk in BUILD_FEATURES) {
    if (Object.prototype.hasOwnProperty.call(BUILD_FEATURES, bk)) {
      liveCfg.features[bk] = !!BUILD_FEATURES[bk];
    }
  }

  var hits = Object.create(null);
  var hookedModules = Object.create(null);
  var quietSeen = typeof WeakSet === "function" ? new WeakSet() : null;
  var wrappedFns = typeof WeakSet === "function" ? new WeakSet() : null;
  var voiceState = { joinedAt: 0, joinedMonoMs: 0, channelId: null, mutedChannelId: null, selfUserId: null, timerHandle: null, alerted60m: false };
  var draftsMap = Object.create(null);
  var voiceMuteFn = null;
  var collapseFoldersFn = null;
  var linkingOpenUrlFn = null;
  var cachedFileModule = null;
  var initialSyncFired = false;
  var lastCfgRefreshMs = 0;

  function monoNowMs() {
    try {
      if (G.performance && typeof G.performance.now === "function") {
        var t = Math.floor(G.performance.now());
        if (isFinite(t) && t >= 0) return t;
      }
    } catch (_) {}
    return Date.now();
  }

  function stopVoiceTimerHandle() {
    if (voiceState.timerHandle && typeof clearInterval === "function") {
      try { clearInterval(voiceState.timerHandle); } catch (_) {}
    }
    voiceState.timerHandle = null;
  }

  function clearVoiceTimer() {
    stopVoiceTimerHandle();
    voiceState.alerted60m = false;
  }

  function startVoiceTimer() {
    clearVoiceTimer();
    if (!isOn("voice_call_timer_alert") || typeof setInterval !== "function") return;
    voiceState.timerHandle = setInterval(function () {
      if (!voiceState.channelId || !voiceState.joinedMonoMs) {
        clearVoiceTimer();
        return;
      }
      var elapsedSec = Math.floor((monoNowMs() - voiceState.joinedMonoMs) / 1000);
      if (elapsedSec >= 3600 && !voiceState.alerted60m) {
        voiceState.alerted60m = true;
        stopVoiceTimerHandle();
        recordHit("voice_call_timer_alert");
        bridgeCall("voice_elapsed", String(elapsedSec), voiceState.channelId || "");
      }
    }, 30000);
  }

  function safeStoreListen(store, listener) {
    if (!store || typeof listener !== "function") return function () {};
    try {
      if (typeof store.addChangeListener === "function") {
        store.addChangeListener(listener);
        return function () {
          try {
            if (typeof store.removeChangeListener === "function") store.removeChangeListener(listener);
          } catch (_) {}
        };
      }
    } catch (_) {}
    return function () {};
  }

  function safeWrap(obj, key, makeWrapper) {
    try {
      var orig = obj[key];
      if (typeof orig !== "function") return false;
      if (wrappedFns && wrappedFns.has(orig)) return false;
      var wrapped = makeWrapper(orig);
      if (wrappedFns) wrappedFns.add(wrapped);
      var desc = Object.getOwnPropertyDescriptor(obj, key);
      if (desc && !desc.writable && desc.configurable) {
        Object.defineProperty(obj, key, { configurable: true, enumerable: !!desc.enumerable, writable: true, value: wrapped });
        return true;
      }
      if (!desc || desc.writable) {
        obj[key] = wrapped;
        return true;
      }
    } catch (_) {}
    return false;
  }

  function refreshConfigIfStale() {
    var now = Date.now();
    if (now - lastCfgRefreshMs > 8000) {
      lastCfgRefreshMs = now;
      refreshConfig();
    }
  }

  var TRACKING_PARAMS = Object.create(null);
  var TP_LIST = [
    "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
    "fbclid", "gclid", "dclid", "msclkid", "igsh", "igshid", "si", "ref_src",
    "_ga", "_gl", "mc_cid", "mc_eid", "pp", "ved", "ei"
  ];
  for (var tpi = 0; tpi < TP_LIST.length; tpi++) TRACKING_PARAMS[TP_LIST[tpi]] = 1;

  function isOn(id) {
    if (liveCfg.paused) return false;
    return !!liveCfg.features[id];
  }

  function recordHit(tag) {
    hits[tag] = (hits[tag] || 0) + 1;
    if (hits[tag] === 1 || hits[tag] % 25 === 0) {
      bridgeCall("hit", tag, String(hits[tag]));
    }
  }

  function getFileModule() {
    if (cachedFileModule && typeof cachedFileModule.moveFile === "function") return cachedFileModule;
    var names = ["NativeFileModule", "RTNFileManager", "FileModule", "DCDFileManager"];
    try {
      if (G.__turboModuleProxy) {
        for (var i = 0; i < names.length; i++) {
          var fm = G.__turboModuleProxy(names[i]);
          if (fm && typeof fm.moveFile === "function") {
            cachedFileModule = fm;
            return fm;
          }
        }
      }
      if (G.nativeModuleProxy) {
        for (var j = 0; j < names.length; j++) {
          var fm2 = G.nativeModuleProxy[names[j]];
          if (fm2 && typeof fm2.moveFile === "function") {
            cachedFileModule = fm2;
            return fm2;
          }
        }
      }
      if (G.NativeModules) {
        for (var k = 0; k < names.length; k++) {
          var fm3 = G.NativeModules[names[k]];
          if (fm3 && typeof fm3.moveFile === "function") {
            cachedFileModule = fm3;
            return fm3;
          }
        }
      }
    } catch (_) {}
    return null;
  }

  function bridgeCall(cmd, arg1, arg2, cb) {
    try {
      var fm = getFileModule();
      if (!fm || typeof fm.moveFile !== "function") return;
      var p = fm.moveFile("zaxor-discord-v1:" + cmd, arg1 || "", arg2 || "");
      if (p && typeof p.then === "function" && typeof cb === "function") {
        p.then(function (val) { try { cb(val); } catch (_) {} }, function () {});
      }
    } catch (_) {}
  }

  function refreshConfig() {
    bridgeCall("config", "", "", function (raw) {
      if (typeof raw !== "string" || !raw) return;
      try {
        var parsed = JSON.parse(raw);
        if (typeof parsed.paused === "boolean") liveCfg.paused = parsed.paused;
        if (parsed.features && typeof parsed.features === "object") {
          for (var k in parsed.features) {
            if (Object.prototype.hasOwnProperty.call(parsed.features, k)) {
              liveCfg.features[k] = !!parsed.features[k];
            }
          }
        }
        if (typeof parsed.keywords === "string") {
          var parts = parsed.keywords.split(",");
          var out = [];
          for (var i = 0; i < parts.length; i++) {
            var kw = parts[i].trim().toLowerCase();
            if (kw.length >= 2) out.push(kw);
          }
          liveCfg.keywords = out;
        }
      } catch (_) {}
    });
  }

  function cleanUrl(url) {
    if (typeof url !== "string" || url.indexOf("?") < 0) return url;
    var hashIdx = url.indexOf("#");
    var qIdx = url.indexOf("?");
    if (hashIdx >= 0 && hashIdx < qIdx) return url;
    var base = url.slice(0, qIdx);
    var query = hashIdx >= 0 ? url.slice(qIdx + 1, hashIdx) : url.slice(qIdx + 1);
    var frag = hashIdx >= 0 ? url.slice(hashIdx) : "";
    if (!query) return base + frag;
    var pairs = query.split("&");
    var kept = [];
    for (var i = 0; i < pairs.length; i++) {
      var pair = pairs[i];
      if (!pair) continue;
      var eq = pair.indexOf("=");
      var key = (eq >= 0 ? pair.slice(0, eq) : pair).toLowerCase();
      if (TRACKING_PARAMS[key] || key.indexOf("utm_") === 0) continue;
      kept.push(pair);
    }
    return kept.length ? (base + "?" + kept.join("&") + frag) : (base + frag);
  }

  function cleanTextUrls(text) {
    if (typeof text !== "string" || text.indexOf("http") < 0) return text;
    return text.replace(/https?:\/\/[^\s<>()]+/gi, function (u) {
      var cleaned = cleanUrl(u);
      if (cleaned !== u) recordHit("clean_tracking_links");
      return cleaned;
    });
  }

  function rewriteEmbedSegment(seg) {
    var changed = false;
    var out = seg
      .replace(/(^|\s)https?:\/\/(?:www\.|mobile\.)?(?:twitter\.com|x\.com)(\/[A-Za-z0-9_]+\/status\/\d+)/gi, function (_, pre, rest) {
        changed = true;
        return pre + "https://fxtwitter.com" + rest;
      })
      .replace(/(^|\s)https?:\/\/(?:www\.)?instagram\.com(\/(?:p|reel|reels)\/[A-Za-z0-9_-]+)/gi, function (_, pre, rest) {
        changed = true;
        return pre + "https://ddinstagram.com" + rest;
      })
      .replace(/(^|\s)https?:\/\/(?:www\.|vm\.|vt\.)?tiktok\.com(\/[^\s<>()]+)/gi, function (_, pre, rest) {
        changed = true;
        return pre + "https://vxtiktok.com" + rest;
      })
      .replace(/(^|\s)https?:\/\/(?:www\.|old\.|np\.)?reddit\.com(\/r\/[^\s<>()]+)/gi, function (_, pre, rest) {
        changed = true;
        return pre + "https://rxddit.com" + rest;
      });
    if (changed) recordHit("fix_social_embeds");
    return out;
  }

  function fixSocialEmbeds(text) {
    if (typeof text !== "string" || text.indexOf("http") < 0) return text;
    var parts = text.split(/(```[\s\S]*?```)/g);
    for (var i = 0; i < parts.length; i += 2) {
      parts[i] = rewriteEmbedSegment(parts[i]);
    }
    return parts.join("");
  }

  function expandTimestamps(text) {
    if (typeof text !== "string" || text.indexOf("@") < 0) return text;
    var nowSec = Math.floor(Date.now() / 1000);
    var changed = false;
    var out = text.replace(/@now\b/gi, function () {
      changed = true;
      return "<t:" + nowSec + ":R>";
    }).replace(/@(?:\+|in\s+)(\d+)([mhd])\b/gi, function (full, nStr, unit) {
      var n = parseInt(nStr, 10);
      if (!isFinite(n) || n <= 0) return full;
      var u = unit.toLowerCase();
      var mult = u === "d" ? 86400 : (u === "h" ? 3600 : 60);
      changed = true;
      return "<t:" + (nowSec + n * mult) + ":R>";
    });
    if (changed) recordHit("timestamp_shortcuts");
    return out;
  }

  function luhnValid(digits) {
    if (!digits || digits.length < 13 || digits.length > 19) return false;
    var sum = 0;
    var dbl = false;
    for (var i = digits.length - 1; i >= 0; i--) {
      var n = digits.charCodeAt(i) - 48;
      if (n < 0 || n > 9) return false;
      if (dbl) {
        n *= 2;
        if (n > 9) n -= 9;
      }
      sum += n;
      dbl = !dbl;
    }
    return (sum % 10) === 0;
  }

  function hasSecretRisk(text) {
    if (typeof text !== "string" || !text) return null;
    if (/mfa\.[A-Za-z0-9_-]{20,}/.test(text)) {
      return "Discord MFA authentication token";
    }
    if (/[A-Za-z0-9_-]{24,28}\.[A-Za-z0-9_-]{6}\.[A-Za-z0-9_-]{25,45}/.test(text)) {
      return "Discord authentication token";
    }
    if (/https?:\/\/(?:ptb\.|canary\.)?discord(?:app)?\.com\/api\/webhooks\/\d+\/[A-Za-z0-9_-]{20,}/i.test(text)) {
      return "Discord webhook secret URL";
    }
    if (/-----BEGIN [A-Z ]*PRIVATE KEY-----/.test(text)) {
      return "Private cryptographic key";
    }
    if (/\b(?:AKIA|ASIA)[0-9A-Z]{16}\b/.test(text)) {
      return "AWS access key ID";
    }
    if (/\b(?:ghp|gho|ghu|ghs|ghr)_[A-Za-z0-9]{36}\b/.test(text) || /\bgithub_pat_[A-Za-z0-9_]{22,}\b/.test(text)) {
      return "GitHub personal access token";
    }
    if (/\bsk-(?:proj-|ant-|live-|test-)?[A-Za-z0-9_-]{20,}\b/.test(text)) {
      return "API secret key";
    }
    if (/\bBearer\s+[A-Za-z0-9._~+/=-]{20,}\b/i.test(text)) {
      return "Bearer authorization token";
    }
    var cardMatches = text.match(/\b(?:\d[ -]?){13,19}\b/g);
    if (cardMatches) {
      for (var ci = 0; ci < cardMatches.length; ci++) {
        var digits = cardMatches[ci].replace(/[ -]/g, "");
        if (/^(?:4\d{12}(?:\d{3})?|5[1-5]\d{14}|2(?:22[1-9]|2[3-9]\d|[3-6]\d{2}|7[01]\d|720)\d{12}|3[47]\d{13})$/.test(digits) && luhnValid(digits)) {
          return "Payment card number";
        }
      }
    }
    return null;
  }

  function splitMessageText(text, limit, maxChunks) {
    var chunks = [];
    var remaining = text;
    while (remaining.length > limit && chunks.length < maxChunks - 1) {
      var cut = remaining.lastIndexOf("\n", limit);
      if (cut < Math.floor(limit * 0.5)) cut = remaining.lastIndexOf(" ", limit);
      if (cut < Math.floor(limit * 0.5)) cut = limit;
      chunks.push(remaining.slice(0, cut).trimEnd());
      remaining = remaining.slice(cut).trimStart();
    }
    if (remaining.length > 0) chunks.push(remaining.slice(0, limit));
    return chunks;
  }

  function delayMs(ms) {
    return new Promise(function (resolve) {
      if (typeof setTimeout === "function") setTimeout(resolve, ms);
      else resolve();
    });
  }

  function stripCdnDownscale(url) {
    if (typeof url !== "string") return url;
    if (!/^https:\/\/(?:cdn\.discordapp\.com|media\.discordapp\.net)\//i.test(url)) return url;
    var qIdx = url.indexOf("?");
    if (qIdx < 0) return url;
    var hashIdx = url.indexOf("#");
    if (hashIdx >= 0 && hashIdx < qIdx) return url;
    var base = url.slice(0, qIdx);
    var query = hashIdx >= 0 ? url.slice(qIdx + 1, hashIdx) : url.slice(qIdx + 1);
    var frag = hashIdx >= 0 ? url.slice(hashIdx) : "";
    var pairs = query.split("&");
    var kept = [];
    var stripped = false;
    for (var i = 0; i < pairs.length; i++) {
      var p = pairs[i];
      var eq = p.indexOf("=");
      var k = (eq >= 0 ? p.slice(0, eq) : p).toLowerCase();
      if (k === "width" || k === "height" || k === "format" || k === "quality") {
        stripped = true;
        continue;
      }
      if (p) kept.push(p);
    }
    if (stripped) recordHit("full_res_images");
    return kept.length ? (base + "?" + kept.join("&") + frag) : (base + frag);
  }

  function anonymizeFilename(name) {
    if (typeof name !== "string" || !name) return name;
    var dot = name.lastIndexOf(".");
    var ext = (dot > 0 && dot >= name.length - 8) ? name.slice(dot).toLowerCase().replace(/[^a-z0-9.]/g, "") : "";
    var rnd = Math.floor(Math.random() * 1e9).toString(36) + Date.now().toString(36).slice(-4);
    recordHit("anonymous_file_names");
    return "media_" + rnd + ext;
  }

  function divideDecimalString(decStr, divisor) {
    var rem = 0;
    var quot = 0;
    for (var i = 0; i < decStr.length; i++) {
      var d = decStr.charCodeAt(i) - 48;
      if (d < 0 || d > 9) return NaN;
      rem = rem * 10 + d;
      var q = Math.floor(rem / divisor);
      quot = quot * 10 + q;
      rem = rem - q * divisor;
    }
    return quot;
  }

  function decodeSnowflakeDate(id) {
    if (typeof id !== "string" || !/^\d{17,20}$/.test(id)) return null;
    try {
      var offsetMs = divideDecimalString(id, 4194304);
      if (!isFinite(offsetMs) || offsetMs < 0) return null;
      var ms = offsetMs + 1420070400000;
      if (!isFinite(ms)) return null;
      return new Date(ms).toISOString().slice(0, 10);
    } catch (_) {
      return null;
    }
  }

  function applyKeywordSpoiler(msg) {
    if (!msg || typeof msg.content !== "string" || !liveCfg.keywords.length) return;
    var lower = msg.content.toLowerCase();
    for (var i = 0; i < liveCfg.keywords.length; i++) {
      if (lower.indexOf(liveCfg.keywords[i]) >= 0) {
        if (msg.content.indexOf("||") !== 0) {
          msg.content = "||" + msg.content + "||";
          recordHit("local_bookmarks_filter");
        }
        return;
      }
    }
  }

  function extractHost(url) {
    var m = /^https?:\/\/([^/?#\s>]+)/i.exec(url);
    if (!m) return null;
    var authority = m[1];
    var atIdx = authority.lastIndexOf("@");
    if (atIdx >= 0) authority = authority.slice(atIdx + 1);
    return authority.toLowerCase();
  }

  function revealMarkdownLinks(msg) {
    if (!msg || typeof msg.content !== "string" || msg.content.indexOf("](") < 0) return;
    msg.content = msg.content.replace(/\[([^\]\[\r\n]{1,512})\]\(<?(https?:\/\/[^>\s)]+)>?(?:\s+"[^"]*")?\)/gi, function (full, label, url) {
      var host = extractHost(url);
      if (!host || label.toLowerCase().indexOf(host) >= 0) return full;
      recordHit("reveal_masked_links");
      return "[" + label + " (" + host + ")](" + url + ")";
    });
  }

  function patchExportObject(exp, modId) {
    if (!exp || (typeof exp !== "object" && typeof exp !== "function")) return;

    // 1. FluxDispatcher detection
    if (typeof exp.dispatch === "function" && typeof exp.subscribe === "function" && typeof exp.register === "function" && !exp.__zaxorFlux) {
      exp.__zaxorFlux = true;
      var origDispatch = exp.dispatch;
      exp.dispatch = function (action) {
        try {
          if (action && typeof action.type === "string") {
            var t = action.type;
            if (t === "LOGOUT") {
              draftsMap = Object.create(null);
              voiceState.selfUserId = null;
              voiceState.channelId = null;
              voiceState.joinedAt = 0;
              voiceState.joinedMonoMs = 0;
              clearVoiceTimer();
            } else if (t === "CONNECTION_OPEN" && action.user && action.user.id) {
              voiceState.selfUserId = action.user.id;
              refreshConfig();
              if (isOn("collapse_folders_on_launch") && typeof collapseFoldersFn === "function") {
                try {
                  collapseFoldersFn();
                  recordHit("collapse_folders_on_launch");
                } catch (_) {}
              }
            } else if (t === "APP_STATE_UPDATE" && action.state === "active") {
              refreshConfig();
            } else if (isOn("block_analytics") && (t === "TRACK" || t.indexOf("ANALYTICS_") === 0 || t === "IMPRESSION_EVENT")) {
              recordHit("block_analytics");
              return;
            } else if ((t === "MESSAGE_CREATE" || t === "MESSAGE_UPDATE") && action.message) {
              if (t === "MESSAGE_CREATE" && isOn("hide_system_messages") && (action.message.type >= 7 && action.message.type <= 11)) {
                recordHit("hide_system_messages");
                return;
              }
              if (isOn("reveal_masked_links")) revealMarkdownLinks(action.message);
              if (isOn("local_bookmarks_filter")) applyKeywordSpoiler(action.message);
            } else if (t === "LOAD_MESSAGES_SUCCESS" && Array.isArray(action.messages)) {
              if (isOn("hide_system_messages")) {
                action.messages = action.messages.filter(function (msg) {
                  var drop = msg && msg.type >= 7 && msg.type <= 11;
                  if (drop) recordHit("hide_system_messages");
                  return !drop;
                });
              }
              for (var mi = 0; mi < action.messages.length; mi++) {
                var m = action.messages[mi];
                if (isOn("reveal_masked_links")) revealMarkdownLinks(m);
                if (isOn("local_bookmarks_filter")) applyKeywordSpoiler(m);
              }
            } else if (t === "DRAFT_CHANGE" && isOn("persistent_drafts") && action.channelId) {
              if (action.draft) draftsMap[action.channelId] = action.draft;
              else delete draftsMap[action.channelId];
              recordHit("persistent_drafts");
            } else if (t === "VOICE_STATE_UPDATES" && Array.isArray(action.voiceStates)) {
              for (var vi = 0; vi < action.voiceStates.length; vi++) {
                var vs = action.voiceStates[vi];
                if (!vs || !voiceState.selfUserId || vs.userId !== voiceState.selfUserId) continue;
                if (!vs.channelId) {
                  voiceState.channelId = null;
                  voiceState.joinedAt = 0;
                  voiceState.joinedMonoMs = 0;
                  voiceState.mutedChannelId = null;
                  clearVoiceTimer();
                } else if (vs.sessionId && voiceState.channelId !== vs.channelId) {
                  voiceState.channelId = vs.channelId;
                  voiceState.joinedAt = Date.now();
                  voiceState.joinedMonoMs = monoNowMs();
                  if (isOn("voice_call_timer_alert")) {
                    recordHit("voice_call_timer_alert");
                    startVoiceTimer();
                  }
                  if (isOn("auto_mute_voice_join") && voiceState.mutedChannelId !== vs.channelId && !vs.selfMute && typeof voiceMuteFn === "function") {
                    voiceState.mutedChannelId = vs.channelId;
                    try {
                      voiceMuteFn();
                      recordHit("auto_mute_voice_join");
                    } catch (_) {}
                  }
                }
              }
            } else if (t === "CALL_IDLE_TIMEOUT" && isOn("prevent_afk_disconnect")) {
              recordHit("prevent_afk_disconnect");
              return;
            }
          }
        } catch (_) {}
        return origDispatch.apply(this, arguments);
      };
      recordHit("flux_hooked");
    }

    // 2. Voice AudioActions (toggleSelfMute)
    if (typeof exp.toggleSelfMute === "function" && typeof exp.toggleSelfDeaf === "function" && !voiceMuteFn) {
      voiceMuteFn = function () { exp.toggleSelfMute(); };
    }

    // 3. Call confirmation guard (DM call / startCall)
    if (typeof exp.call === "function" && typeof exp.stopRinging === "function" && !exp.__zaxorCallGuard) {
      exp.__zaxorCallGuard = true;
      var origCall = exp.call;
      var lastCallTap = -1;
      exp.call = function () {
        if (isOn("confirm_calls_reactions")) {
          var now = monoNowMs();
          if (lastCallTap < 0 || (now - lastCallTap > 3500)) {
            lastCallTap = now;
            recordHit("confirm_calls_reactions");
            return;
          }
          lastCallTap = -1;
        }
        return origCall.apply(this, arguments);
      };
    }

    // 4. Upload filename anonymizer
    if (typeof exp.uploadFiles === "function" && !exp.__zaxorUploadAnon) {
      exp.__zaxorUploadAnon = true;
      var origUpload = exp.uploadFiles;
      exp.uploadFiles = function (payload) {
        try {
          if (isOn("anonymous_file_names") && payload && Array.isArray(payload.uploads)) {
            for (var ui = 0; ui < payload.uploads.length; ui++) {
              var u = payload.uploads[ui];
              if (u && typeof u.filename === "string") u.filename = anonymizeFilename(u.filename);
            }
          }
        } catch (_) {}
        return origUpload.apply(this, arguments);
      };
    }

    // 5. MessageActions (sendMessage & editMessage)
    if (typeof exp.sendMessage === "function" && typeof exp.editMessage === "function" && !exp.__zaxorMsgActions) {
      exp.__zaxorMsgActions = true;
      var origSend = exp.sendMessage;
      var origEdit = exp.editMessage;
      exp.editMessage = function (channelId, messageId, message) {
        try {
          if (message && typeof message.content === "string") {
            if (isOn("clean_tracking_links")) message.content = cleanTextUrls(message.content);
            if (isOn("fix_social_embeds")) message.content = fixSocialEmbeds(message.content);
            if (isOn("timestamp_shortcuts")) message.content = expandTimestamps(message.content);
            if (isOn("send_safety_guard")) {
              var editRisk = hasSecretRisk(message.content);
              if (editRisk) {
                recordHit("send_safety_guard");
                return Promise.resolve();
              }
            }
          }
        } catch (_) {}
        return origEdit.apply(this, arguments);
      };
      exp.sendMessage = function (channelId, message, arg2, options) {
        try {
          if (channelId && draftsMap[channelId]) delete draftsMap[channelId];
          if (message && typeof message.content === "string") {
            var content = message.content;
            if (isOn("clean_tracking_links")) content = cleanTextUrls(content);
            if (isOn("fix_social_embeds")) content = fixSocialEmbeds(content);
            if (isOn("timestamp_shortcuts")) content = expandTimestamps(content);
            if (isOn("send_safety_guard")) {
              var risk = hasSecretRisk(content);
              if (risk) {
                recordHit("send_safety_guard");
                return Promise.resolve();
              }
            }
            message.content = content;
            if (isOn("quiet_replies_default") && options && options.messageReference && (!quietSeen || !quietSeen.has(options))) {
              if (quietSeen) quietSeen.add(options);
              if (!options.allowedMentions) options.allowedMentions = {};
              if (options.allowedMentions.replied_user === undefined) {
                options.allowedMentions.replied_user = false;
                recordHit("quiet_replies_default");
              }
            }
            refreshConfigIfStale();
            if (isOn("split_long_messages") && content.length > 1990) {
              var parts = splitMessageText(content, 1950, 5);
              if (parts.length > 1) {
                recordHit("split_long_messages");
                var self = this;
                var chain = Promise.resolve();
                for (var pi = 0; pi < parts.length; pi++) {
                  (function (chunk, idx) {
                    chain = chain.then(function () {
                      var sendNext = function () {
                        var cloneMsg = { content: chunk, tts: false };
                        return origSend.call(self, channelId, idx === 0 ? Object.assign({}, message, { content: chunk }) : cloneMsg, arg2, idx === 0 ? options : undefined);
                      };
                      return idx === 0 ? sendNext() : delayMs(750).then(sendNext);
                    });
                  })(parts[pi], pi);
                }
                return chain;
              }
            }
          }
        } catch (_) {}
        return origSend.apply(this, arguments);
      };
      recordHit("msg_actions_hooked");
    }

    // 6. Analytics / Sentry JS sinks
    var promiseNoops = ["drainEventsQueue", "submitEventsImmediately", "flushQueuedEvents", "sendTelemetryEvent"];
    for (var pn = 0; pn < promiseNoops.length; pn++) {
      var fnName = promiseNoops[pn];
      if (typeof exp[fnName] === "function" && !exp["__zaxor_" + fnName]) {
        (function (obj, key) {
          var orig = obj[key];
          obj["__zaxor_" + key] = true;
          obj[key] = function () {
            if (isOn("block_analytics")) {
              recordHit("block_analytics");
              return Promise.resolve();
            }
            return orig.apply(this, arguments);
          };
        })(exp, fnName);
      }
    }

    if (typeof exp.shouldShowGiftButton === "function") {
      safeWrap(exp, "shouldShowGiftButton", function (origGift) {
        return function () {
          if (isOn("hide_gift_button") || isOn("hide_nitro_upsells")) {
            recordHit("hide_gift_button");
            return false;
          }
          return origGift.apply(this, arguments);
        };
      });
    }

    if (typeof exp.isQuestBarVisible === "function") {
      safeWrap(exp, "isQuestBarVisible", function (origQ) {
        return function () {
          if (isOn("hide_quest_banner")) {
            recordHit("hide_quest_banner");
            return false;
          }
          return origQ.apply(this, arguments);
        };
      });
    }

    if (typeof exp.getAvatarDecoration === "function") {
      safeWrap(exp, "getAvatarDecoration", function (origDec) {
        return function () {
          if (isOn("hide_cosmetics_flair")) {
            recordHit("hide_cosmetics_flair");
            return null;
          }
          return origDec.apply(this, arguments);
        };
      });
    }

    if (typeof exp.isBlocked === "function" && typeof exp.isIgnored === "function") {
      safeWrap(exp, "isBlocked", function (origB) {
        return function () {
          var res = origB.apply(this, arguments);
          if (res && isOn("hide_blocked_messages")) recordHit("hide_blocked_messages");
          return res;
        };
      });
    }

    if (typeof exp.getChannelName === "function") {
      safeWrap(exp, "getChannelName", function (origCn) {
        return function () {
          var name = origCn.apply(this, arguments);
          if (isOn("clean_channel_names") && typeof name === "string" && name.indexOf("-") >= 0) {
            recordHit("clean_channel_names");
            return name.replace(/-/g, " ").trim();
          }
          return name;
        };
      });
    }

    if (typeof exp.collapseAllFolders === "function" && !collapseFoldersFn) {
      collapseFoldersFn = function () { exp.collapseAllFolders(); };
    }

    var upsellUiFns = ["shouldShowNitroUpsell", "isNitroUpsellVisible", "canShowUpsell", "shouldShowShopTab"];
    for (var uu = 0; uu < upsellUiFns.length; uu++) {
      var uName = upsellUiFns[uu];
      if (typeof exp[uName] === "function") {
        safeWrap(exp, uName, function (origUpsell) {
          return function () {
            if (isOn("hide_nitro_upsells")) {
              recordHit("hide_nitro_upsells");
              return false;
            }
            return origUpsell.apply(this, arguments);
          };
        });
      }
    }

    if (typeof exp.shouldTruncateBio === "function") {
      safeWrap(exp, "shouldTruncateBio", function (origTrunc) {
        return function () {
          if (isOn("always_expand_bios")) {
            recordHit("always_expand_bios");
            return false;
          }
          return origTrunc.apply(this, arguments);
        };
      });
    }

    if (typeof exp.getUserProfile === "function") {
      safeWrap(exp, "getUserProfile", function (origProf) {
        return function (userId) {
          var p = origProf.apply(this, arguments);
          try {
            if (p && typeof p === "object") {
              var outP = (Object.isFrozen(p) || !Object.isExtensible(p)) ? Object.assign({}, p) : p;
              if (typeof userId === "string" && isOn("snowflake_creation_dates") && !outP._zaxorDateAdded) {
                var created = decodeSnowflakeDate(userId);
                if (created) {
                  var badge = "Created " + created;
                  if (typeof outP.bio === "string" && outP.bio.indexOf(badge) < 0) {
                    outP.bio = outP.bio.length > 0 ? (outP.bio + "\n" + badge) : badge;
                  }
                  outP._zaxorDateAdded = true;
                  recordHit("snowflake_creation_dates");
                }
              }
              if (isOn("always_expand_bios") && !outP._zaxorBioExpanded) {
                outP._zaxorBioExpanded = true;
                if (outP.truncated === true) outP.truncated = false;
                recordHit("always_expand_bios");
              }
              return outP;
            }
          } catch (_) {}
          return p;
        };
      });
    }

    if (typeof exp.confirmDelete === "function") {
      safeWrap(exp, "confirmDelete", function (origDel) {
        return function (channel, msg) {
          if (isOn("quick_delete_messages") && exp.deleteMessage && channel && msg) {
            recordHit("quick_delete_messages");
            return exp.deleteMessage(channel.id, msg.id);
          }
          return origDel.apply(this, arguments);
        };
      });
    }

    if (typeof exp.getMediaProxyUrl === "function" && !exp.__zaxorFullRes) {
      exp.__zaxorFullRes = true;
      var origProxy = exp.getMediaProxyUrl;
      exp.getMediaProxyUrl = function () {
        var res = origProxy.apply(this, arguments);
        return isOn("full_res_images") ? stripCdnDownscale(res) : res;
      };
    }

    if (typeof exp.openURL === "function" && !exp.__zaxorOpenUrl && typeof exp.canOpenURL === "function") {
      exp.__zaxorOpenUrl = true;
      var origOpen = exp.openURL;
      linkingOpenUrlFn = origOpen.bind(exp);
      exp.openURL = function (url) {
        var nextUrl = isOn("clean_tracking_links") ? cleanUrl(url) : url;
        return origOpen.call(this, nextUrl);
      };
    }

    // Capture NativeFileModule dynamically as Metro loads it (zero hardcoded Metro module IDs!)
    if (!cachedFileModule && typeof exp.moveFile === "function" &&
        (typeof exp.readAsset === "function" || typeof exp.fileExists === "function" || typeof exp.removeFile === "function")) {
      cachedFileModule = exp;
      if (!initialSyncFired) {
        initialSyncFired = true;
        refreshConfig();
      }
    }

    // External browser override for Discord's in-app URL opener
    if (typeof exp.openUrl === "function" && !exp.__zaxorExtUrl) {
      exp.__zaxorExtUrl = true;
      var origCustomOpen = exp.openUrl;
      exp.openUrl = function (url) {
        var nextUrl = isOn("clean_tracking_links") ? cleanUrl(url) : url;
        if (isOn("open_links_externally") && typeof nextUrl === "string" && /^https?:\/\//i.test(nextUrl) && typeof linkingOpenUrlFn === "function") {
          recordHit("open_links_externally");
          return linkingOpenUrlFn(nextUrl);
        }
        return origCustomOpen.call(this, nextUrl);
      };
    }
  }

  // Wrap global.__d (Metro module definer) -- zero hardcoded numeric module IDs!
  function installMetroHook() {
    if (typeof G.__d !== "function" || G.__d.__zaxorWrapped) return false;
    var origDefine = G.__d;
    function wrappedDefine(factory, modId, depMap) {
      if (typeof factory !== "function" || hookedModules[modId]) {
        return origDefine.call(this, factory, modId, depMap);
      }
      hookedModules[modId] = true;
      var wrappedFactory = function (globalObj, requireFn, metroImportDefault, metroImportAll, moduleObj, exportsObj, depMapArg) {
        var ret = factory.apply(this, arguments);
        try {
          if (moduleObj && moduleObj.exports) {
            patchExportObject(moduleObj.exports, modId);
            if (moduleObj.exports.default && moduleObj.exports.default !== moduleObj.exports) {
              patchExportObject(moduleObj.exports.default, modId);
            }
          }
        } catch (_) {}
        return ret;
      };
      return origDefine.call(this, wrappedFactory, modId, depMap);
    }
    wrappedDefine.__zaxorWrapped = true;
    G.__d = wrappedDefine;
    return true;
  }

  if (!installMetroHook()) {
    try {
      var realD;
      Object.defineProperty(G, "__d", {
        configurable: true,
        enumerable: true,
        get: function () { return realD; },
        set: function (fn) {
          realD = fn;
          if (typeof fn === "function" && !fn.__zaxorWrapped) {
            delete G.__d;
            G.__d = fn;
            installMetroHook();
          }
        }
      });
    } catch (_) {}
  }

  /*__ZAXOR_TEST_HOOKS_START__*/
  if (G.__ZAXOR_ENABLE_TEST_HOOKS__ === true && typeof G.__ZAXOR_NODE_TEST_ENV__ === "boolean") {
    Object.defineProperty(G, "__ZAXOR_DISCORD_TEST__", {
      configurable: true,
      enumerable: false,
      value: {
        liveCfg: liveCfg,
        hits: hits,
        voiceState: voiceState,
        cleanUrl: cleanUrl,
        cleanTextUrls: cleanTextUrls,
        fixSocialEmbeds: fixSocialEmbeds,
        expandTimestamps: expandTimestamps,
        hasSecretRisk: hasSecretRisk,
        splitMessageText: splitMessageText,
        stripCdnDownscale: stripCdnDownscale,
        anonymizeFilename: anonymizeFilename,
        decodeSnowflakeDate: decodeSnowflakeDate,
        applyKeywordSpoiler: applyKeywordSpoiler,
        revealMarkdownLinks: revealMarkdownLinks,
        patchExportObject: patchExportObject,
        safeStoreListen: safeStoreListen,
        clearVoiceTimer: clearVoiceTimer
      }
    });
  }
  /*__ZAXOR_TEST_HOOKS_END__*/

  if (typeof setTimeout === "function") {
    try {
      setTimeout(refreshConfig, 1500);
      setTimeout(refreshConfig, 5000);
    } catch (_) {}
  }
})(typeof globalThis !== "undefined" ? globalThis : this);
