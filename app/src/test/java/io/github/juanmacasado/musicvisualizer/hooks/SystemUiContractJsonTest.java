// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import static org.junit.Assert.assertEquals;

import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.FieldSpec;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.MethodSpec;
import io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.TypeSpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** Keeps scripts/systemui-contract.json, read by check-reference.py, in sync with the contract. */
public final class SystemUiContractJsonTest {
    @Test
    public void jsonFileMatchesTheContract() throws IOException {
        Path file = Path.of(System.getProperty("contract.json"));
        String expected = json();
        if (Boolean.parseBoolean(System.getProperty("contract.update"))) {
            Files.write(file, expected.getBytes(StandardCharsets.UTF_8));
        }
        String actual =
                Files.exists(file)
                        ? new String(Files.readAllBytes(file), StandardCharsets.UTF_8)
                        : "";
        assertEquals(
                "scripts/systemui-contract.json is out of date. Run: ./gradlew"
                        + " :app:testDebugUnitTest -PupdateSystemUiContract",
                expected,
                actual);
    }

    static String json() {
        List<String> types = new ArrayList<>();
        for (TypeSpec t : SystemUiContract.TYPES) {
            types.add(
                    object(
                            "key",
                            str(t.key()),
                            "names",
                            strings(t.names()),
                            "required",
                            t.required()));
        }
        List<String> methods = new ArrayList<>();
        for (MethodSpec m : SystemUiContract.METHODS) {
            methods.add(
                    object(
                            "owner", str(m.owner()),
                            "name", str(m.name()),
                            "descriptor", str(m.descriptor()),
                            "required", m.required(),
                            "group", m.group() == null ? "null" : str(m.group())));
        }
        return "{\n"
                + "  \"generatedBy\": \"SystemUiContractJsonTest; do not edit\",\n"
                + "  \"package\": "
                + str(Constants.SYSTEMUI_PACKAGE)
                + ",\n"
                + "  \"types\": "
                + array(types)
                + ",\n"
                + "  \"fields\": "
                + array(fields(SystemUiContract.FIELDS))
                + ",\n"
                + "  \"windowGuards\": "
                + array(fields(SystemUiContract.WINDOW_GUARDS))
                + ",\n"
                + "  \"methods\": "
                + array(methods)
                + "\n"
                + "}\n";
    }

    private static List<String> fields(List<FieldSpec> specs) {
        List<String> result = new ArrayList<>();
        for (FieldSpec f : specs) {
            result.add(
                    object(
                            "owner", str(f.owner()),
                            "name", str(f.name()),
                            "types", strings(f.types()),
                            "sinceSdk", f.sinceSdk(),
                            "required", f.required()));
        }
        return result;
    }

    private static String object(Object... pairs) {
        StringBuilder out = new StringBuilder("{");
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) out.append(", ");
            out.append(str((String) pairs[i])).append(": ").append(pairs[i + 1]);
        }
        return out.append('}').toString();
    }

    private static String array(List<String> items) {
        return items.isEmpty() ? "[]" : "[\n    " + String.join(",\n    ", items) + "\n  ]";
    }

    private static String strings(List<String> values) {
        List<String> quoted = new ArrayList<>();
        for (String value : values) quoted.add(str(value));
        return "[" + String.join(", ", quoted) + "]";
    }

    private static String str(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
