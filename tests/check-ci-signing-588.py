#!/usr/bin/env python3
"""588: CI debug APKs must be signed with the installed persistent development key.

587 installed the keystore in $HOME/.android, but AGP on hosted runners never read it and
signed every CI APK with a new one-time key. Source guard (the behaviour runs on CI):
  * app/build.gradle takes the debug keystore from VINYL_DEBUG_KEYSTORE when it is set;
  * verify.yml exports VINYL_DEBUG_KEYSTORE after installing and checking the secret;
  * verify.yml fails if the built APK is not signed by the release certificate.
"""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CERT = 'b997a84ca1d3f363ea848cdc28c88658e63de06a8780df331d4d6d22b161d2c0'
gradle = (ROOT / 'app/build.gradle').read_text()
verify = (ROOT / '.github/workflows/verify.yml').read_text()
problems = []
if "System.getenv('VINYL_DEBUG_KEYSTORE')" not in gradle or 'debug {' not in gradle.split('signingConfigs', 1)[1].split('buildTypes', 1)[0]:
    problems.append('app/build.gradle does not configure the debug signing key from VINYL_DEBUG_KEYSTORE')
step = verify.split('Configure persistent development signing', 1)[1].split('- name:', 1)[0]
if 'VINYL_DEBUG_KEYSTORE=' not in step or CERT not in step:
    problems.append('the signing step does not check the secret and export VINYL_DEBUG_KEYSTORE')
ident = verify.split('Verify APK identity and package qualified downloads', 1)[1].split('- name:', 1)[0]
if 'Signer #1 certificate SHA-256 digest' not in ident or CERT not in ident:
    problems.append('the APK identity step does not check the built APK certificate')
if '94c4be41... signed CI APKs' in verify:
    problems.append('verify.yml still repeats the 587 claim that the secret held 94c4be41')
if problems:
    print('\n'.join('FAIL: ' + p for p in problems))
    sys.exit(1)
print('PASS check-ci-signing-588: CI signs with the installed key and checks the APK certificate')
