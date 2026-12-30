#!/usr/bin/env python3
"""Pin the Kotlin Libre 3 backfill path: a finished gap is stored in Room before marks persist."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
manager = (root / "Common/src/main/java/com/zkcarl/zhitang/drivers/libre3/Libre3BleManager.kt").read_text(encoding="utf-8")
plan = manager.split("private fun planBackfill(", 1)[1].split("private fun sendNextControl(", 1)[0]
assert "lastHistoricLifeCount < committed" in plan
assert "Libre3ControlCommand.historicalFrom(from, linkIsLingo)" in plan
flush = manager.split("private fun flushBackfill(", 1)[1].split("private fun storedTimestamps(", 1)[0]
assert "storeBackfill(minutes, history, beforeMs)" in flush
assert "if (stored) {\n            persistMarks()" in flush
store = manager.split("private fun storeBackfill(", 1)[1].split("private fun exportHistoryToHealthConnect(", 1)[0]
assert "VirtualGlucoseSensorBridge.importHistory(" in store
assert "backfill = true" in store
assert "failOnStorageError = true" in store
print("PASS: Libre 3 Kotlin backfill stores Room from the gap before persisting marks")
