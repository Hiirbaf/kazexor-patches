#!/usr/bin/env python3
"""Automated verification tests for Zaxor Shared Android Device Coordinator (Section 28)."""

from __future__ import annotations

import concurrent.futures
import json
import os
import tempfile
import time
import unittest
from pathlib import Path

import zaxor_device_coordinator as coord


class SharedDeviceCoordinatorTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.base = Path(self.tmp.name)
        self.serial = "49d8c506"

    def tearDown(self) -> None:
        self.tmp.cleanup()

    def test_fifo_ordering_duplicate_prevention_and_handover(self) -> None:
        j1 = coord.enqueue_job(self.base, self.serial, "soundcloud", "com.soundcloud.android", "sha_sc_1", "agent-sc")
        self.assertEqual("QUEUED", j1["status"])
        self.assertEqual(1, j1["position"])

        # Duplicate submission of same (serial, package, sha256) must be deduplicated
        dup = coord.enqueue_job(self.base, self.serial, "soundcloud", "com.soundcloud.android", "sha_sc_1", "agent-sc-2")
        self.assertEqual("DUPLICATE_QUEUED", dup["status"])
        self.assertEqual(j1["job_id"], dup["job_id"])

        j2 = coord.enqueue_job(self.base, self.serial, "netflix", "com.netflix.mediaclient", "sha_nf_1", "agent-nf")
        self.assertEqual("QUEUED", j2["status"])
        self.assertEqual(2, j2["position"])

        # Non-head job cannot cut in front of head
        blocked = coord.try_acquire(self.base, self.serial, j2["job_id"])
        self.assertFalse(blocked["acquired"])
        self.assertEqual("NOT_HEAD_OF_QUEUE", blocked["reason"])

        # Head acquires exclusive ownership
        acq1 = coord.try_acquire(self.base, self.serial, j1["job_id"])
        self.assertTrue(acq1["acquired"])
        tok1 = acq1["token"]

        # Second job sees DEVICE_BUSY while first owns device
        busy = coord.try_acquire(self.base, self.serial, j2["job_id"])
        self.assertFalse(busy["acquired"])
        self.assertEqual("DEVICE_BUSY", busy["reason"])

        # Heartbeat succeeds with valid token and fails with forged token
        self.assertTrue(coord.heartbeat(self.base, self.serial, tok1)["ok"])
        self.assertFalse(coord.heartbeat(self.base, self.serial, "forged-token")["ok"])

        # Release hands over to j2 and invalidates tok1
        rel = coord.release(self.base, self.serial, tok1)
        self.assertTrue(rel["released"])
        self.assertEqual(j2["job_id"], rel["next_queued_job_id"])
        self.assertFalse(coord.validate_token(self.base, self.serial, tok1))
        self.assertEqual(2, coord.adb_exec(self.base, self.serial, tok1, "adb", ["shell", "true"]))

        # Now j2 acquires cleanly
        acq2 = coord.try_acquire(self.base, self.serial, j2["job_id"])
        self.assertTrue(acq2["acquired"])
        self.assertTrue(coord.validate_token(self.base, self.serial, acq2["token"]))
        self.assertTrue(coord.release(self.base, self.serial, acq2["token"])["released"])

    def test_simultaneous_multi_thread_acquisition_has_single_winner(self) -> None:
        jobs = [
            coord.enqueue_job(self.base, self.serial, f"app-{i}", f"com.example.app{i}", f"sha-{i}", f"owner-{i}")
            for i in range(6)
        ]

        def attempt(job_id: str) -> bool:
            return bool(coord.try_acquire(self.base, self.serial, job_id)["acquired"])

        with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
            results = list(pool.map(attempt, [j["job_id"] for j in jobs]))
        self.assertEqual(1, sum(results), "Exactly one job (head of FIFO) may acquire ownership")
        self.assertTrue(results[0], "Only FIFO head job must win")

    def test_crash_recovery_never_steals_live_pid_but_recovers_dead_pid(self) -> None:
        # 1. Live PID with expired TTL must NOT be stolen
        j_live = coord.enqueue_job(self.base, self.serial, "app-live", "com.live", "sha-live", "live-owner", pid=os.getpid(), ttl_sec=0.05)
        acq_live = coord.try_acquire(self.base, self.serial, j_live["job_id"], pid=os.getpid())
        self.assertTrue(acq_live["acquired"])
        j_wait = coord.enqueue_job(self.base, self.serial, "app-wait", "com.wait", "sha-wait", "wait-owner")
        time.sleep(0.1)
        still_busy = coord.try_acquire(self.base, self.serial, j_wait["job_id"])
        self.assertFalse(still_busy["acquired"], "Must never steal ownership from a live owning process")
        coord.release(self.base, self.serial, acq_live["token"])

        # 2. Dead PID (999999) with expired TTL IS safely recovered when waiting job acquires
        state_file = self.base / "state.json"
        acq_wait = coord.try_acquire(self.base, self.serial, j_wait["job_id"], pid=999999)
        self.assertTrue(acq_wait["acquired"])
        j_next = coord.enqueue_job(self.base, self.serial, "app-next", "com.next", "sha-next", "next-owner")
        with open(state_file, "r", encoding="utf-8") as fh:
            data = json.load(fh)
        data["devices"][self.serial]["active"]["last_heartbeat_at"] = time.time() - 500.0
        data["devices"][self.serial]["active"]["ttl_sec"] = 1.0
        with open(state_file, "w", encoding="utf-8") as fh:
            json.dump(data, fh)

        acq_next = coord.try_acquire(self.base, self.serial, j_next["job_id"])
        self.assertTrue(acq_next["acquired"])
        self.assertEqual(j_wait["job_id"], acq_next["recovered_previous"])
        coord.release(self.base, self.serial, acq_next["token"])

    def test_forbids_disruptive_adb_commands(self) -> None:
        j = coord.enqueue_job(self.base, self.serial, "sc", "com.soundcloud.android", "sha-x", "owner-x")
        tok = coord.try_acquire(self.base, self.serial, j["job_id"])["token"]
        self.assertEqual(3, coord.adb_exec(self.base, self.serial, tok, "adb", ["kill-server"]))
        self.assertEqual(3, coord.adb_exec(self.base, self.serial, tok, "adb", ["logcat", "-c"]))
        coord.release(self.base, self.serial, tok)


if __name__ == "__main__":
    unittest.main()
