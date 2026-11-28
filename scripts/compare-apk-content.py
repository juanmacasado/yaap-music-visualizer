#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Require a signed APK to carry exactly the files of an unsigned APK built from source.

APK signature scheme v3 adds a signing block outside the ZIP entries, and apksigner may change
alignment padding, so the files are compared by name, compression method and content.
"""
import hashlib
import sys
import zipfile


def entries(path):
    result = {}
    with zipfile.ZipFile(path) as apk:
        for info in apk.infolist():
            if info.filename in result:
                raise SystemExit(f'FAIL: duplicate entry {info.filename} in {path}')
            # ZipFile.read also checks each entry's CRC.
            result[info.filename] = (info.compress_type, hashlib.sha256(apk.read(info)).hexdigest())
    return result


if len(sys.argv) != 3:
    raise SystemExit('Usage: compare-apk-content.py SIGNED.apk UNSIGNED-FROM-SOURCE.apk')
signed, source = entries(sys.argv[1]), entries(sys.argv[2])
if signed != source:
    for name in sorted(signed.keys() | source.keys()):
        if signed.get(name) != source.get(name):
            print(f'DIFF {name}: signed={signed.get(name)} source={source.get(name)}', file=sys.stderr)
    raise SystemExit('FAIL: the signed APK does not match the APK built from the tag')
print(f'PASS: the signed APK carries exactly the {len(source)} files built from the tag')
