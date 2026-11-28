#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Check the essential SystemUI contract of a local YAAP APK without running it."""
import argparse
import json
from pathlib import Path
import re

from dex_inventory import inventory

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('apk', type=Path)
parser.add_argument('--sdk', type=int, default=37, help='SDK of the device build (default: 37)')
args = parser.parse_args()
if args.sdk < 35:
    parser.error('Android SDK 35 or later is required')
root = Path(__file__).resolve().parents[1]
data = inventory(args.apk)
classes = data['classes']
passed = []
missing = []
optional = []


def dex_type(name):
    return 'Lcom/android/systemui/' + name.replace('.', '/') + ';'


def klass(name):
    return classes.get(dex_type(name), {})


def field(owner, name, *types, required=True):
    entries = [f for f in klass(owner).get('fields', []) if f['name'] == name]
    label = owner + '.' + name
    if len(entries) == 1 and entries[0]['type'] in types and not (entries[0]['access'] & 8):
        passed.append(label)
    elif required:
        missing.append(label)
    else:
        optional.append(label)


def has_method(owner, name, descriptor):
    return any(m['name'] == name and m['descriptor'] == descriptor and m['codeOffset'] != 0
               and not (m['access'] & 8) for m in klass(owner).get('methods', []))


def method(owner, name, descriptor, required=True):
    label = owner + '.' + name + descriptor
    if has_method(owner, name, descriptor):
        passed.append(label)
    elif required:
        missing.append(label)
    else:
        optional.append(label)


state = 'shade.NotificationShadeWindowState'
window = 'shade.NotificationShadeWindowControllerImpl'
media = 'media.NotificationMediaManager' if klass('media.NotificationMediaManager') else 'statusbar.NotificationMediaManager'
scrim = 'statusbar.phone.ScrimController'
udfps = 'biometrics.UdfpsController'
params = 'biometrics.shared.model.UdfpsOverlayParams'
older = {'isOnOrGoingToDream': 36, 'isAnimatingGoneToAod': 37,
         'isAnimatingSurfaceBehind': 37, 'launchingActivityFromWidget': 37}
source = (root / 'app/src/main/java/io/github/juanmacasado/musicvisualizer/hooks/VisualizerRuntime.java').read_text()
declaration = re.search(r'BLOCKERS\s*=\s*\{(.*?)\};', source, re.DOTALL)
if declaration is None:
    raise SystemExit('BLOCKERS not found in VisualizerRuntime.java')
blockers = re.findall(r'"([A-Za-z]+)"', declaration.group(1))
field(state, 'keyguardShowing', 'Z')
field(state, 'statusBarState', 'I')
for name in blockers:
    # Even on an older SDK, a present field must have the expected type.
    present = any(f['name'] == name for f in klass(state).get('fields', []))
    field(state, name, 'Z', required=present or args.sdk >= older.get(name, 35))
field(window, 'mCurrentState', dex_type(state))
field(window, 'mWindowRootView', 'Landroid/view/ViewGroup;', 'Landroid/widget/FrameLayout;',
      dex_type('scene.ui.view.WindowRootView'), dex_type('shade.NotificationShadeWindowView'))
field(media, 'mMediaController', 'Landroid/media/session/MediaController;')
field(media, 'mMediaMetadata', 'Landroid/media/MediaMetadata;')
for field_name, field_type in [('mMediaNotificationKey', 'Ljava/lang/String;'),
                               ('mMediaDataManager', dex_type('media.controls.domain.pipeline.MediaDataManager')),
                               ('mNotifCollection', dex_type('statusbar.notification.collection.NotifCollection'))]:
    field(media, field_name, field_type, required=False)
field(scrim, 'mState', dex_type('statusbar.phone.ScrimState'))
for name in ('mScreenOn', 'mIsBouncerToGoneTransitionRunning', 'mOccludeAnimationPlaying', 'mTransitioningToFullShade'):
    field(scrim, name, 'Z')
for name in ('mBouncerHiddenFraction', 'mInFrontAlpha'):
    field(scrim, name, 'F')
field(udfps, 'mOnFingerDown', 'Z')
field(udfps, 'mOverlayParams', dex_type(params))
field(params, 'sensorBounds', 'Landroid/graphics/Rect;')
for name in ('rotation', 'naturalDisplayWidth', 'naturalDisplayHeight'):
    field(params, name, 'I')
method(window, 'apply', '(' + dex_type(state) + ')V')
roots = ('scene.ui.view.WindowRootView', 'shade.NotificationShadeWindowView')
for owner in roots:
    method(owner, 'onAttachedToWindow', '()V', required=False)
if not any(has_method(owner, 'onAttachedToWindow', '()V') for owner in roots):
    missing.append('At least one supported shade root attachment')
method(media, 'dispatchUpdateMediaMetaData', '()V', required=False)
method(scrim, 'updateScrims', '()V')
method(scrim, 'applyAndDispatchState', '()V')
method(udfps, 'onFingerDown', '(JIFFFFFJJZ)V')
method(udfps, 'onFingerUp', '(JLandroid/view/View;IFFFFFJJZ)V')
print(json.dumps({'apk_sha256': data['sha256'], 'sdk': args.sdk, 'passed': len(passed),
                  'missing_required': missing, 'missing_optional': optional,
                  'verdict': 'incompatible' if missing else 'static check passed; runtime unverified'}, indent=2))
raise SystemExit(1 if missing else 0)
