#!/usr/bin/env python3
"""Unit and concurrency tests for the Shared-Device FIFO Coordinator & ADB Broker."""

import json
import os
import subprocess
import sys
import tempfile
import threading
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent / "device_coordinator.py"


class DeviceCoordinatorTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.env = dict(os.environ)
        self.env["KAZEXOR_DEVICE_COORD_DIR"] = self.tmp.name
        self.serial = "TEST_SERIAL_49D8C506"

    def tearDown(self):
        self.tmp.cleanup()

    def run_cli(self, *args):
        proc = subprocess.run(
            [sys.executable, str(SCRIPT), *args],
            env=self.env,
            capture_output=True,
            text=True,
            check=False,
        )
        return proc.returncode, proc.stdout.strip(), proc.stderr.strip()

    def test_fifo_ordering_duplicate_prevention_stale_token_and_release(self):
        # 1. Enqueue Job 1 and duplicate Job 1
        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "chatgpt",
            "--package", "com.openai.chatgpt", "--sha256", "aaa111", "--owner", "agent-a",
            "--pid", str(os.getpid()),
        )
        self.assertEqual(rc, 0)
        j1 = json.loads(out)
        self.assertFalse(j1["duplicate"])
        self.assertEqual(j1["position"], 0)

        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "chatgpt",
            "--package", "com.openai.chatgpt", "--sha256", "aaa111", "--owner", "agent-a",
            "--pid", str(os.getpid()),
        )
        self.assertEqual(rc, 0)
        dup = json.loads(out)
        self.assertTrue(dup["duplicate"])
        self.assertEqual(dup["job_id"], j1["job_id"])

        # 2. Enqueue Job 2 (different app)
        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "locket",
            "--package", "com.locket.Locket", "--sha256", "bbb222", "--owner", "agent-b",
            "--pid", str(os.getpid()),
        )
        self.assertEqual(rc, 0)
        j2 = json.loads(out)
        self.assertEqual(j2["position"], 1)

        # 3. Job 2 MUST NOT jump ahead of Job 1 in FIFO queue
        rc, out, _ = self.run_cli("acquire", "--serial", self.serial, "--job-id", j2["job_id"])
        self.assertEqual(rc, 1)
        self.assertFalse(json.loads(out)["acquired"])

        # 4. Job 1 acquires cleanly
        rc, out, _ = self.run_cli(
            "acquire", "--serial", self.serial, "--job-id", j1["job_id"], "--pid", str(os.getpid())
        )
        self.assertEqual(rc, 0)
        acq1 = json.loads(out)
        self.assertTrue(acq1["acquired"])
        tok1 = acq1["token"]

        # 5. Live Job 1 cannot be stolen by recover or Job 2
        rc, out, _ = self.run_cli("recover", "--serial", self.serial)
        self.assertEqual(rc, 0)
        self.assertFalse(json.loads(out)["recovered"])
        rc, _, _ = self.run_cli("acquire", "--serial", self.serial, "--job-id", j2["job_id"])
        self.assertEqual(rc, 1)

        # 6. Heartbeat succeeds with valid token, fails with wrong token
        rc, _, _ = self.run_cli("heartbeat", "--serial", self.serial, "--token", tok1)
        self.assertEqual(rc, 0)
        rc, _, _ = self.run_cli("heartbeat", "--serial", self.serial, "--token", "bad-token")
        self.assertEqual(rc, 3)

        # 7. Release Job 1 -> stale tok1 is immediately rejected by heartbeat & adb broker
        rc, out, _ = self.run_cli("release", "--serial", self.serial, "--token", tok1, "--status", "COMPLETED")
        self.assertEqual(rc, 0)
        self.assertTrue(json.loads(out)["released"])

        rc, _, _ = self.run_cli("heartbeat", "--serial", self.serial, "--token", tok1)
        self.assertEqual(rc, 3)
        rc, _, err = self.run_cli("adb", "--serial", self.serial, "--token", tok1, "--", "get-state")
        self.assertEqual(rc, 3)
        self.assertIn("Stale or invalid", err)

        # 8. Job 2 can now acquire and rejects forbidden kill-server command
        rc, out, _ = self.run_cli(
            "acquire", "--serial", self.serial, "--job-id", j2["job_id"], "--pid", str(os.getpid())
        )
        self.assertEqual(rc, 0)
        tok2 = json.loads(out)["token"]
        rc, _, err = self.run_cli("adb", "--serial", self.serial, "--token", tok2, "--", "kill-server")
        self.assertEqual(rc, 4)
        self.assertIn("forbidden", err)

        rc, _, _ = self.run_cli("release", "--serial", self.serial, "--token", tok2, "--status", "COMPLETED")
        self.assertEqual(rc, 0)

    def test_dead_owner_crash_recovery_and_simultaneous_contenders(self):
        # Enqueue live job, acquire and simulate crash by recording dead PID (9999999) on the active lease
        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "crashed",
            "--package", "com.dead.app", "--sha256", "dead00", "--owner", "dead-agent",
            "--pid", str(os.getpid()),
        )
        self.assertEqual(rc, 0)
        j_dead = json.loads(out)["job_id"]
        rc, _, _ = self.run_cli("acquire", "--serial", self.serial, "--job-id", j_dead, "--pid", "9999999")
        self.assertEqual(rc, 0)

        # Enqueue 4 simultaneous contenders; only queue head should win after dead owner auto-recovers
        job_ids = []
        for i in range(4):
            rc, out, _ = self.run_cli(
                "enqueue", "--serial", self.serial, "--project", f"p{i}",
                "--package", f"com.app.p{i}", "--sha256", f"hash{i}", "--owner", f"a{i}",
                "--pid", str(os.getpid()),
            )
            self.assertEqual(rc, 0)
            job_ids.append(json.loads(out)["job_id"])

        results = {}
        threads = []

        def contender(jid):
            rc_c, out_c, _ = self.run_cli("acquire", "--serial", self.serial, "--job-id", jid, "--pid", str(os.getpid()))
            results[jid] = (rc_c, json.loads(out_c))

        for jid in job_ids:
            t = threading.Thread(target=contender, args=(jid,))
            threads.append(t)
            t.start()
        for t in threads:
            t.join()

        winners = [jid for jid, (rc_c, _) in results.items() if rc_c == 0]
        self.assertEqual(winners, [job_ids[0]], "Exactly the FIFO head must win after dead-owner recovery")
        tok = results[job_ids[0]][1]["token"]
        rc, _, _ = self.run_cli("release", "--serial", self.serial, "--token", tok, "--status", "COMPLETED")
        self.assertEqual(rc, 0)

    def test_dead_queued_head_recovery_cancel_and_adb_security_hardening(self):
        # 1. Dead queued head MUST auto-prune so live follower does not deadlock FIFO!
        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "dead-q",
            "--package", "com.dead.q", "--sha256", "deadq1", "--owner", "crashed-q",
            "--pid", "9999998",
        )
        self.assertEqual(rc, 0)
        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "live-q",
            "--package", "com.live.q", "--sha256", "liveq1", "--owner", "live-agent",
            "--pid", str(os.getpid()),
        )
        self.assertEqual(rc, 0)
        live_job = json.loads(out)["job_id"]

        rc, out, _ = self.run_cli("acquire", "--serial", self.serial, "--job-id", live_job, "--pid", str(os.getpid()))
        self.assertEqual(rc, 0)
        tok = json.loads(out)["token"]

        # 2. Leading global flags (-s, -H) and disruptive subcommands (disconnect, tcpip, root) MUST be blocked!
        for bad in (["-s", "OTHER", "shell", "id"], ["-H", "localhost", "kill-server"], ["disconnect"], ["tcpip", "5555"], ["root"]):
            rc, _, err = self.run_cli("adb", "--serial", self.serial, "--token", tok, "--", *bad)
            self.assertEqual(rc, 4, f"Expected exit 4 for forbidden adb args {bad}, got {rc} ({err})")
            self.assertIn("forbidden", err.lower())

        # 3. Invalid --adb-path pointing to a non-adb binary MUST be rejected!
        rc, _, err = self.run_cli("adb", "--serial", self.serial, "--token", tok, "--adb-path", sys.executable, "--", "get-state")
        self.assertEqual(rc, 4)
        self.assertIn("Invalid --adb-path", err)

        # 4. KAZEXOR_LEASE_TOKEN env var works for heartbeat and release!
        env_tok = dict(self.env)
        env_tok["KAZEXOR_LEASE_TOKEN"] = tok
        p_hb = subprocess.run([sys.executable, str(SCRIPT), "heartbeat", "--serial", self.serial], env=env_tok, capture_output=True, text=True)
        self.assertEqual(p_hb.returncode, 0)
        p_rel = subprocess.run([sys.executable, str(SCRIPT), "release", "--serial", self.serial, "--status", "COMPLETED"], env=env_tok, capture_output=True, text=True)
        self.assertEqual(p_rel.returncode, 0)

        # 5. Enqueue without explicit --pid records parent PID (alive!), not ephemeral CLI PID; cancel removes cleanly.
        rc, out, _ = self.run_cli(
            "enqueue", "--serial", self.serial, "--project", "ppid-test",
            "--package", "com.ppid.test", "--sha256", "ppid1", "--owner", "ppid-agent",
        )
        self.assertEqual(rc, 0)
        ppid_job = json.loads(out)["job_id"]
        rc, out, _ = self.run_cli("cancel", "--serial", self.serial, "--job-id", ppid_job)
        self.assertEqual(rc, 0)
        self.assertTrue(json.loads(out)["canceled"])


if __name__ == "__main__":
    unittest.main(verbosity=2)
