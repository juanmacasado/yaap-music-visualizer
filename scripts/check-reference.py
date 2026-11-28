#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Check a local SystemUI APK against the module's SystemUI contract without running it.

The contract is scripts/systemui-contract.json, generated from SystemUiContract.java.
"""
import argparse
import json
from pathlib import Path

from dex_inventory import inventory

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('apk', type=Path)
parser.add_argument('--sdk', type=int, default=37, help='SDK of the device build (default: 37)')
args = parser.parse_args()
if args.sdk < 35:
    parser.error('Android SDK 35 or later is required')
contract = json.loads((Path(__file__).resolve().parent / 'systemui-contract.json').read_text())
package = contract['package']
candidates = [package + '.' + name for spec in contract['types'] for name in spec['names']]
data = inventory(args.apk, candidates)
classes = data['classes']
passed = []
missing = []
optional = []


def dex_type(name):
    return 'L' + (package + '.' + name).replace('.', '/') + ';'


# The first candidate class present in the APK for each contract type.
resolved = {}
for spec in contract['types']:
    found = next((name for name in spec['names'] if dex_type(name) in classes), None)
    if found:
        resolved[spec['key']] = found
    elif spec['required']:
        missing.append(package + '.' + spec['names'][0])


def descriptor(value):
    """Expand @key; into the resolved class's DEX type."""
    if value.startswith('@'):
        key = value[1:-1]
        return dex_type(resolved[key]) if key in resolved else None
    return value


def report(label, ok, required):
    if ok:
        passed.append(label)
    elif required:
        missing.append(label)
    else:
        optional.append(label)


def check_field(spec):
    owner = resolved.get(spec['owner'])
    label = (owner or spec['owner']) + '.' + spec['name']
    entries = [f for f in classes.get(dex_type(owner), {}).get('fields', [])
               if f['name'] == spec['name']] if owner else []
    accepted = {descriptor(t) for t in spec['types']}
    ok = len(entries) == 1 and entries[0]['type'] in accepted and not entries[0]['access'] & 8
    # A field that exists must have the expected type, even before the SDK that requires it.
    report(label, ok, spec['required'] and (bool(entries) or args.sdk >= spec['sinceSdk']))


def method_exists(spec):
    owner = resolved.get(spec['owner'])
    if not owner:
        return False
    wanted = ''.join(descriptor(part) or '?' for part in split(spec['descriptor']))
    return any(m['name'] == spec['name'] and m['descriptor'] == wanted and m['codeOffset'] != 0
               and not m['access'] & 8 for m in classes[dex_type(owner)].get('methods', []))


def split(method_descriptor):
    """Split a descriptor into tokens so @key; references can be expanded."""
    tokens, at = [], 0
    while at < len(method_descriptor):
        end = method_descriptor.index(';', at) + 1 if method_descriptor[at] in 'L@' else at + 1
        tokens.append(method_descriptor[at:end])
        at = end
    return tokens


for spec in contract['fields'] + contract['windowGuards']:
    check_field(spec)
groups = {}
for spec in contract['methods']:
    ok = method_exists(spec)
    label = (resolved.get(spec['owner']) or spec['owner']) + '.' + spec['name'] + spec['descriptor']
    if spec['group']:
        groups[spec['group']] = groups.get(spec['group'], False) or ok
        report(label, ok, False)
    else:
        report(label, ok, spec['required'])
for group, ok in groups.items():
    if not ok:
        missing.append('At least one ' + group)
print(json.dumps({'apk_sha256': data['sha256'], 'sdk': args.sdk, 'passed': len(passed),
                  'missing_required': missing, 'missing_optional': optional,
                  'verdict': 'incompatible' if missing else 'static check passed; runtime unverified'},
                 indent=2))
raise SystemExit(1 if missing else 0)
