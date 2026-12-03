package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keyframed camera paths for the trailer (env {@code AVATARBENDING_SHOWCASE_CAMPATH} = a JSON file):
 * {@code {"<family>/<variant>_<hold>": [{"t": -1.0, "eye": [r,u,f], "look": [r,u,f], "fov": 50}, ...]}}.
 * {@code t} is seconds relative to the take's release tick; eye and look are in the caster frame. Between keys
 * eye, look and fov ease with smoothstep per segment; before the first key the first holds, after the last the last.
 * Unset env or a take without an entry: nothing changes.
 */
final class CameraPaths {
    /** One evaluated camera: eye, look (caster frame) and vertical FOV. */
    record View(double[] eye, double[] look, double fov) {}

    private record Key(double t, double[] eye, double[] look, double fov) {}

    private static Map<String, List<Key>> paths;

    private CameraPaths() {}

    private static synchronized Map<String, List<Key>> load() {
        if (paths != null) return paths;
        Map<String, List<Key>> out = new HashMap<>();
        String file = System.getenv("AVATARBENDING_SHOWCASE_CAMPATH");
        if (file != null && !file.isBlank()) {
            try {
                JsonObject root = JsonParser.parseString(Files.readString(Path.of(file.trim()), StandardCharsets.UTF_8)).getAsJsonObject();
                for (var e : root.entrySet()) {
                    List<Key> keys = new ArrayList<>();
                    for (JsonElement k : e.getValue().getAsJsonArray()) {
                        JsonObject o = k.getAsJsonObject();
                        keys.add(new Key(o.get("t").getAsDouble(), vec(o.getAsJsonArray("eye")), vec(o.getAsJsonArray("look")),
                                o.has("fov") ? o.get("fov").getAsDouble() : 56.0));
                    }
                    keys.sort(Comparator.comparingDouble(Key::t));
                    if (!keys.isEmpty()) out.put(e.getKey(), keys);
                }
                AvatarBending.LOGGER.info("[showcase] camera paths for {} take(s) from {}", out.size(), file);
            } catch (Exception ex) {
                AvatarBending.LOGGER.error("[showcase] cannot read AVATARBENDING_SHOWCASE_CAMPATH={}: {}", file, ex.toString());
            }
        }
        paths = out;
        return out;
    }

    private static double[] vec(JsonArray a) {
        return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    static boolean has(String key) { return key != null && load().containsKey(key); }

    /** The camera at {@code seconds} after release ({@code -Infinity} = before the clock starts: the first key). */
    static View at(String key, double seconds) {
        List<Key> ks = load().get(key);
        if (ks == null) return null;
        Key first = ks.get(0), last = ks.get(ks.size() - 1);
        if (seconds <= first.t()) return new View(first.eye(), first.look(), first.fov());
        if (seconds >= last.t()) return new View(last.eye(), last.look(), last.fov());
        for (int i = 0; i + 1 < ks.size(); i++) {
            Key a = ks.get(i), b = ks.get(i + 1);
            if (seconds > b.t()) continue;
            double u = b.t() == a.t() ? 1.0 : (seconds - a.t()) / (b.t() - a.t());
            u = u * u * (3 - 2 * u);
            return new View(mix(a.eye(), b.eye(), u), mix(a.look(), b.look(), u), a.fov() + (b.fov() - a.fov()) * u);
        }
        return new View(last.eye(), last.look(), last.fov());
    }

    private static double[] mix(double[] a, double[] b, double u) {
        return new double[]{a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u};
    }
}
