// SPDX-License-Identifier: GPL-3.0-only
import dev.yaap.musicenhancer.hooks.EntryPoint;

public final class EntryPointBootTest {
    public static void main(String[] args) {
        // android.jar deliberately has no runtime. Instantiating here catches any return
        // of Android service or Looper access during the entry point constructor.
        new EntryPoint();
        System.out.println("PASS: Xposed entry point can be constructed before Android's main Looper");
    }
}
