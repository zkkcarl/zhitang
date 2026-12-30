#!/usr/bin/env python3
"""Check the install/update identity that in-app updates depend on.

Always:
  - default applicationId is com.zkcarl.zhitang
  - APK filenames start with zhitang- (ASCII; older 知糖- releases still update)
  - versionCode does not go backwards from the last published code
  - a changed versionName must raise versionCode

Optional --apk-dir inspects built APK names, and aapt badging when available.
"""
from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path
from shutil import which

ROOT = Path(__file__).resolve().parents[2]
GRADLE = ROOT / 'Common' / 'build.gradle'
LICENSE_INTEGRITY = ROOT / 'Common' / 'src' / 'main' / 'java' / 'com' / 'zkcarl' / 'zhitang' / 'license' / 'LicenseIntegrity.kt'
DEFAULT_KEYSTORE = ROOT / 'Common' / 'everyone.keystore'
LAST_PUBLISHED_NAME = '1.2'
LAST_PUBLISHED_CODE = 1035
APP_ID = 'com.zkcarl.zhitang'
APK_PREFIX = 'zhitang-'
# Strings that must not appear in product source (de-Juggluco C-layer).
FORBIDDEN_IDENTITY = (
    'eveningoutpost',
    'BgEstimate',
    'SendLikexDrip',
    'Juggluco',
    'juggluco.nl',
    'tk.glucodata',
    'tk/glucodata',
    'glucodata.Minute',
    'MirrorJuggluco',
)
FORBIDDEN_SCAN_ROOTS = (
    ROOT / 'Common' / 'src' / 'main',
    ROOT / 'Common' / 'src' / 'mobile',
    ROOT / 'Common' / 'src' / 'wear',
)
# Lines containing these may still mention Juggluco* for one-release import/migrate.
FORBIDDEN_LINE_ALLOW = (
    'JugglucoNG',
    'Juggluco_AutoBackup_',
    'Juggluco)_AutoBackup_',
    'jugglucong',
    'legacy(dirfiles,"juggluco")',
    'dirfiles,"juggluco"',
    'startsWith("juggluco-',
    'startsWith("juggluco_")',
    'startsWith("Juggluco_")',
    'removePrefix("juggluco_")',
    '"Juggluco"',  # bundled alert sound preference stem mapping
    'legacy Juggluco',
    'no juggluco.nl',
    'cutting the eveningoutpost',
    # AAPS broadcasts its temp-basal status line on the xDrip wire action.
    'com.eveningoutpost.dexdrip.ExternalStatusline',
    'com.eveningoutpost.dexdrip.Extras.Statusline',
    # GPL banner / provenance comments retained from upstream (required attribution).
    'This file is part of Juggluco',
    'Juggluco is free software',
    'Juggluco is distributed',
    'along with Juggluco',
    'Juggluco stores the warmup',
    'like Juggluco',
)


def gradle_text() -> str:
    return GRADLE.read_text(encoding='utf-8')


def version() -> tuple[str, int]:
    source = gradle_text()
    name = re.search(r"^\s*appVersionName\s*=\s*'([^']+)'", source, re.M)[1]
    code = int(re.search(r'^\s*appVersionCode\s*=\s*(\d+)', source, re.M)[1])
    return name, code


def allowed_signing_pins() -> list[str]:
    text = LICENSE_INTEGRITY.read_text(encoding='utf-8')
    block = re.search(
        r'ALLOWED_SIGNING_CERT_SHA256_HEX:\s*List<String>\s*=\s*listOf\((.*?)\)',
        text,
        re.S,
    )
    if not block:
        raise ValueError('LicenseIntegrity.ALLOWED_SIGNING_CERT_SHA256_HEX list not found')
    pins = [p.replace(':', '').upper() for p in re.findall(r'"([0-9A-Fa-f:]+)"', block.group(1))]
    if not pins:
        raise ValueError('LicenseIntegrity signing pin list is empty')
    for pin in pins:
        if len(pin) != 64:
            raise ValueError(f'signing pin must be 32-byte SHA-256 hex, got {pin}')
    return pins


def keystore_sha256(keystore: Path, storepass: str, alias: str) -> str:
    keytool = which('keytool')
    if not keytool:
        raise ValueError('keytool not found on PATH')
    out = subprocess.check_output(
        [keytool, '-list', '-v', '-keystore', str(keystore), '-storepass', storepass, '-alias', alias],
        text=True,
        stderr=subprocess.STDOUT,
    )
    match = re.search(r'SHA256:\s*([0-9A-Fa-f:]+)', out)
    if not match:
        raise ValueError(f'no SHA256 fingerprint in keytool output for {keystore.name}')
    return match.group(1).replace(':', '').upper()


def check_signing_pin() -> None:
    pins = allowed_signing_pins()
    if not DEFAULT_KEYSTORE.is_file():
        return
    source = gradle_text()
    # Passwords/aliases must be injected via local.properties / CI secrets, never
    # hardcoded in Common/build.gradle (see item 3 / gitleaks rules).
    if re.search(r'''(storePassword|keyPassword)\s*=\s*["']IDontKnow["']''', source):
        raise ValueError('keystore password must not be hardcoded in Common/build.gradle')
    if re.search(r'''keyAlias\s*=\s*["']thealias["']''', source):
        raise ValueError('keystore alias must not be hardcoded in Common/build.gradle')
    # Historical everyone.keystore credentials (same as scripts/gen-dev-keystore.*).
    # Used only to open the local keystore for the cert-pin check — not a build default.
    storepass = os.environ.get('ZHITANG_STORE_PASSWORD', 'IDontKnow')
    alias = os.environ.get('ZHITANG_KEY_ALIAS', 'thealias')
    digest = keystore_sha256(DEFAULT_KEYSTORE, storepass, alias)
    if digest not in pins:
        raise ValueError(
            f'everyone.keystore SHA-256 {digest} is not in LicenseIntegrity.ALLOWED_SIGNING_CERT_SHA256_HEX'
        )


def check_forbidden_identity() -> None:
    """Fail if product source still carries Juggluco/glucodata wire identity."""
    exts = {'.java', '.kt', '.cpp', '.h', '.hpp', '.c', '.xml'}
    hits: list[str] = []
    for root in FORBIDDEN_SCAN_ROOTS:
        if not root.is_dir():
            continue
        for path in root.rglob('*'):
            if not path.is_file() or path.suffix.lower() not in exts:
                continue
            try:
                text = path.read_text(encoding='utf-8')
            except OSError:
                continue
            for lineno, line in enumerate(text.splitlines(), 1):
                if any(allow in line for allow in FORBIDDEN_LINE_ALLOW):
                    continue
                for needle in FORBIDDEN_IDENTITY:
                    if needle in line:
                        rel = path.relative_to(ROOT)
                        hits.append(f'{rel}:{lineno}: {needle}')
                        break
            if len(hits) >= 40:
                break
        if len(hits) >= 40:
            break
    if hits:
        preview = '\n  '.join(hits[:20])
        raise ValueError(f'forbidden identity strings still present:\n  {preview}')


def check_source() -> None:
    source = gradle_text()
    if f'"{APP_ID}"' not in source and f"'{APP_ID}'" not in source:
        raise ValueError(f'applicationId must default to {APP_ID}')
    if 'applicationId = "com.zkcarl.zhitang"' not in source:
        raise ValueError('applicationId must be com.zkcarl.zhitang')
    if 'outputFileName.set("zhitang-${appVersionName}${suffix}.apk")' not in source:
        raise ValueError('APK outputFileName must start with zhitang-')
    if 'namespace = "com.zkcarl.zhitang"' not in source:
        raise ValueError('Gradle namespace must be com.zkcarl.zhitang')
    name, code = version()
    if code < LAST_PUBLISHED_CODE:
        raise ValueError(f'versionCode {code} is below last published {LAST_PUBLISHED_CODE}')
    if name != LAST_PUBLISHED_NAME and code <= LAST_PUBLISHED_CODE:
        raise ValueError(
            f'versionName {name} changed from {LAST_PUBLISHED_NAME}, so versionCode must exceed {LAST_PUBLISHED_CODE}'
        )
    check_forbidden_identity()
    check_signing_pin()


def find_aapt() -> str | None:
    found = which('aapt')
    if found:
        return found
    sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
    if not sdk:
        return None
    build_tools = Path(sdk) / 'build-tools'
    if not build_tools.is_dir():
        return None
    candidates = sorted(build_tools.glob('*/aapt'), reverse=True) + sorted(build_tools.glob('*/aapt.exe'), reverse=True)
    return str(candidates[0]) if candidates else None


def apk_package_and_code(apk: Path) -> tuple[str | None, int | None]:
    aapt = find_aapt()
    if aapt:
        try:
            out = subprocess.check_output([aapt, 'dump', 'badging', str(apk)], text=True, stderr=subprocess.STDOUT)
            pkg = re.search(r"package: name='([^']+)'", out)
            code = re.search(r"versionCode='(\d+)'", out)
            return (pkg.group(1) if pkg else None, int(code.group(1)) if code else None)
        except (subprocess.CalledProcessError, FileNotFoundError, OSError):
            pass
    # Fallback: AndroidManifest.xml in the APK is binary XML; only names can be checked here.
    with zipfile.ZipFile(apk) as zf:
        if 'AndroidManifest.xml' not in zf.namelist():
            raise ValueError(f'{apk.name} has no AndroidManifest.xml')
    return None, None


def check_apks(apk_dir: Path) -> None:
    apks = sorted(p for p in apk_dir.rglob('*.apk') if p.is_file())
    if not apks:
        raise ValueError(f'no APKs under {apk_dir}')
    name, code = version()
    for apk in apks:
        if not apk.name.startswith(APK_PREFIX):
            raise ValueError(f'{apk.name} must start with {APK_PREFIX}')
        if name not in apk.name:
            raise ValueError(f'{apk.name} does not contain versionName {name}')
        package, apk_code = apk_package_and_code(apk)
        if package and package not in {APP_ID, f'{APP_ID}.debug', f'{APP_ID}.dub', f'{APP_ID}.dub2',
                                       'com.zkcarl.zhitang.ng', 'com.zkcarl.zhitang.ng.debug'}:
            raise ValueError(f'{apk.name} applicationId {package} is not the install identity')
        if apk_code is not None and apk_code not in {code, code + 1_000_000}:
            raise ValueError(f'{apk.name} versionCode {apk_code} does not match gradle {code}')


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument('--apk-dir', type=Path)
    args = parser.parse_args()
    check_source()
    if args.apk_dir:
        check_apks(args.apk_dir)
    name, code = version()
    pins = ','.join(allowed_signing_pins())
    print(
        f'Release contract passed: {APK_PREFIX}{name}.apk, applicationId {APP_ID}, '
        f'versionCode {code}, signingPins={pins}'
    )


if __name__ == '__main__':
    try:
        main()
    except (ValueError, OSError) as error:
        sys.exit(f'Release contract failed: {error}')
