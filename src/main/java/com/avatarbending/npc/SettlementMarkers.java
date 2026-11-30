package com.avatarbending.npc;

import com.avatarbending.AvatarBending;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The NPC spawn markers of each structure template ({@code data/avatarbending/npc_settlements/*.json},
 * built by {@code build_scripts/npc/build_settlement_markers.py} from the world lanes' marker files).
 * Points are template-local feet positions; {@link SettlementPopulator} places them per structure piece.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SettlementMarkers extends SimpleJsonResourceReloadListener {
    public record Point(String marker, int x, int y, int z, String facing, NpcRank rank, NpcRole role, String name) {}

    public record Template(String template, NpcNation nation, List<Point> points) {}

    private static volatile Map<String, Template> byTemplate = Map.of();

    private SettlementMarkers() { super(new Gson(), "npc_settlements"); }

    @SubscribeEvent
    public static void register(AddReloadListenerEvent event) { event.addListener(new SettlementMarkers()); }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Template> out = new HashMap<>();
        files.forEach((id, json) -> {
            try {
                Template t = parse(json.getAsJsonObject());
                out.put(t.template(), t);
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("Bad NPC settlement marker file {}", id, e);
            }
        });
        byTemplate = Map.copyOf(out);
        AvatarBending.LOGGER.info("Loaded NPC markers for {} structure templates", out.size());
    }

    public static Template parse(JsonObject o) {
        List<Point> points = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("points")) {
            JsonObject p = e.getAsJsonObject();
            points.add(new Point(p.get("marker").getAsString(), p.get("x").getAsInt(), p.get("y").getAsInt(),
                    p.get("z").getAsInt(), p.get("facing").getAsString(),
                    NpcRank.valueOf(p.get("rank").getAsString()), NpcRole.valueOf(p.get("role").getAsString()),
                    p.has("name") ? p.get("name").getAsString() : ""));
        }
        return new Template(o.get("template").getAsString(), NpcNation.byKey(o.get("nation").getAsString()), points);
    }

    public static Optional<Template> forTemplate(String template) { return Optional.ofNullable(byTemplate.get(template)); }

    /** Test seam: install markers directly. */
    public static void install(Template t) {
        Map<String, Template> m = new HashMap<>(byTemplate);
        m.put(t.template(), t);
        byTemplate = Map.copyOf(m);
    }
}
