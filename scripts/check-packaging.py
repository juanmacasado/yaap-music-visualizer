#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
android='{http://schemas.android.com/apk/res/android}'
m=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
assert not m.findall('uses-permission'), 'Settings APK must not request audio, internet or storage permissions'
app=m.find('application'); assert app.attrib[android+'allowBackup']=='false'
p=app.find('provider');assert p.attrib[android+'authorities']=='io.github.juanmacasado.musicvisualizer.config'
assert p.attrib[android+'exported']=='true' and p.attrib[android+'grantUriPermissions']=='false'
scopes=ET.parse(root/'app/src/main/res/values/arrays.xml').getroot().find('string-array')
assert [x.text for x in scopes]==['com.android.systemui']
assert (root/'app/src/main/assets/xposed_init').read_text().strip()=='io.github.juanmacasado.musicvisualizer.hooks.EntryPoint'
print('PASS: XML, legacy entry point, SystemUI-only scope and permission-free settings manifest')
