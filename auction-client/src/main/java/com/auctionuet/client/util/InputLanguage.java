package com.auctionuet.client.util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Đọc Unikey/ibus: tiếng Việt thì bật Telex, tiếng Anh thì gõ thẳng. */
public final class InputLanguage {
    private static long checkedAt;
    private static boolean vietnamese = true;

    private InputLanguage() {
    }

    public static boolean vietnamese() {
        long now = System.currentTimeMillis();
        if (now - checkedAt < 150) {
            return vietnamese;
        }
        checkedAt = now;
        vietnamese = detect();
        return vietnamese;
    }

    static boolean fromEngine(String engine) {
        if (engine == null || engine.isBlank()) {
            return true;
        }
        String value = engine.toLowerCase(Locale.ROOT);
        if (value.contains("unikey") || value.contains("bamboo") || value.contains("m17n:vi")
                || value.contains("telex") || value.contains("vni")) {
            return true;
        }
        return !value.contains("xkb:us") && !value.contains("xkb:gb") && !value.contains("eng");
    }

    static boolean fromGnomeSources(String current, String sources) {
        int index = parseCurrent(current);
        String engine = sourceAt(sources, index);
        if (engine == null || engine.isBlank()) {
            return true;
        }
        if (engine.contains("Unikey") || engine.contains("unikey") || engine.contains("Bamboo")) {
            return true;
        }
        return !engine.contains("'us'") && !engine.contains("xkb', 'us");
    }

    private static boolean detect() {
        String engine = run("ibus", "engine");
        if (engine != null && !engine.isBlank()) {
            return fromEngine(engine);
        }
        String mru = run("gsettings", "get", "org.gnome.desktop.input-sources", "mru-sources");
        if (mru != null && mru.contains("(")) {
            return fromGnomeSources("uint32 0", mru);
        }
        return fromGnomeSources(
                run("gsettings", "get", "org.gnome.desktop.input-sources", "current"),
                run("gsettings", "get", "org.gnome.desktop.input-sources", "sources"));
    }

    private static int parseCurrent(String current) {
        if (current == null) {
            return 0;
        }
        int gap = current.lastIndexOf(' ');
        String tail = gap < 0 ? current : current.substring(gap + 1);
        String digits = tail.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return 0;
        }
        return Integer.parseInt(digits);
    }

    private static String sourceAt(String sources, int index) {
        if (sources == null || sources.isBlank()) {
            return "";
        }
        String[] parts = sources.split("\\),");
        if (index < 0 || index >= parts.length) {
            return parts[0];
        }
        return parts[index];
    }

    private static String run(String... command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(200, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return "";
            }
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (Exception ignored) {
            return "";
        }
    }
}
