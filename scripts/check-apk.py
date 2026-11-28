#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.read('assets/xposed_init').strip()==b'io.github.juanmacasado.musicvisualizer.hooks.EntryPoint'
    # DEX type references are expected; class definitions for Xposed must never be bundled.
    from dex_inventory import Dex
    all_defined=set()
    for name in z.namelist():
        if name.endswith('.dex'):
            dex=Dex(z.read(name))
            defined={dex.types[dex.u(dex.u(100)+32*i)] for i in range(dex.u(96))}
            assert not any(t.startswith('Lde/robv/android/xposed/') for t in defined), 'Xposed API must be compile-only'
            all_defined.update(defined)
    assert 'Lio/github/juanmacasado/musicvisualizer/hooks/EntryPoint;' in all_defined, 'EntryPoint missing from DEX'
print('PASS: entry asset retained; Xposed framework classes not packaged')
