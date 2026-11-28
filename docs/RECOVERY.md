# Recovery

If only an effect misbehaves, open the settings app and use **Disable both effects**. For a SystemUI problem, disable **YAAP Music Visualizer** in the Xposed manager. If an existing process still has the module loaded, follow the framework's instructions to reload SystemUI or restart normally.

On a device with ADB and root access already configured, Vector 2.2 can disable this module by package ID:

```bash
adb shell "su -c '/data/adb/modules/zygisk_vector/cli modules disable io.github.juanmacasado.musicvisualizer'"
```

Releases up to 0.3.0-alpha.2 use the package ID `dev.yaap.musicenhancer` instead.

Confirm that the manager lists the module as disabled before reloading it or restarting the device. For other framework versions, use their documented recovery method. Recovery should target the individual module and keep the ROM and user data intact.
