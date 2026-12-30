#!/usr/bin/env python3
"""Pin the Kotlin Libre 3 NFC prefix parser that replaced the proprietary native path."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = (root / "Common/src/main/java/com/zkcarl/zhitang/drivers/libre3/Libre3Nfc.kt").read_text(encoding="utf-8")
assert "fun payloadOffset(data: ByteArray?, payloadSize: Int): Int" in source
assert "fun parsePatchInfo(response: ByteArray?): PatchInfo?" in source
assert "payloadOffset(response, PATCH_INFO_PAYLOAD_SIZE)" in source
header = (root / "Common/src/main/cpp/libre3/nfcmetadata.hpp").read_text(encoding="utf-8")
assert "inline size_t nfcPayloadOffset(" in header
print("PASS: Kotlin Libre 3 NFC parser and remaining nfcmetadata.hpp prefix helper")
