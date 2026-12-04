package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.client.BendingBarOverlay;
import com.avatarbending.client.BendingInput;
import com.avatarbending.client.LoadoutClient;
import com.avatarbending.client.LoadoutScreen;
import com.avatarbending.client.LoadoutScreenOpener;
import com.avatarbending.client.RadialScreen;
import com.avatarbending.core.AbilityLoadout;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.network.Net;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Dev only: scripted UI screenshots ({@code -Davatarbending.showcase=ui}). Runs a sequence over client
 * ticks (set up with chat commands, then drive the real bar, wheel and loadout screen) and saves the
 * main render target (HUD and screens included) as PNGs in {@code <out>/ui/}.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class UiShotDriver {
    private record Step(int ticks, Runnable run) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final List<String> SAVED = new ArrayList<>();
    private static final List<String> NOTES = new ArrayList<>();
    private static final List<String> NOTES_AT_BUILD = NOTES;
    private static boolean started;
    private static boolean finished;
    private static int wait;
    private static String pendingShot;
    private static Runnable onDone;
    private static Path outDir;
    private static String error;

    private UiShotDriver() {}

    public static void start(Runnable done) {
        onDone = done;
        started = true;
        String out = System.getProperty("avatarbending.showcase.out", "run/showcase");
        outDir = Path.of(out).resolve("ui");
        try { Files.createDirectories(outDir); } catch (Exception e) { error = e.toString(); }
        build();
    }

    // ------------------------------------------------------------------ helpers

    private static void then(int waitTicks, Runnable r) { STEPS.add(new Step(waitTicks, r)); }

    private static void cmd(String c) { Minecraft.getInstance().player.connection.sendCommand(c); }

    private static void cmds(int gap, String... all) {
        for (String c : all) then(gap, () -> cmd(c));
    }

    private static void shot(String name) {
        then(2, () -> pendingShot = name);
    }

    private static BenderState state() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : BenderData.of(mc.player).resolve().map(BenderData::state).orElse(null);
    }

    private static List<Ability> roots(Element e) { return Abilities.REGISTRY.familyRoots(e); }

    /** Learns the first {@code count} family roots of the element (the rest stay locked). */
    private static void learn(Element e, int count) {
        List<Ability> r = roots(e);
        for (int i = 0; i < Math.min(count, r.size()); i++) {
            String id = com.avatarbending.ability.AbilityRegistry.shortId(r.get(i).id());
            then(2, () -> cmd("bending learn " + id));
        }
    }

    /** Learns every family root of the element except the one named (it stays a locked card). */
    private static void learnExcept(Element e, String skipShortId, int limit) {
        List<Ability> all = roots(e);
        for (Ability a : all.subList(0, Math.min(limit, all.size()))) {
            String id = com.avatarbending.ability.AbilityRegistry.shortId(a.id());
            if (id.equals(skipShortId)) continue;
            then(2, () -> cmd("bending learn " + id));
        }
    }

    private static void assignLocalAndSend(BenderState st, int slot, String id) {
        var r = com.avatarbending.core.LoadoutRules.assign(st, Element.FIRE, slot, id, true, Element.FIRE);
        if (r == com.avatarbending.core.LoadoutRules.AssignResult.OK) {
            Net.sendToServer(new com.avatarbending.network.CAssignSlotPacket("fire", slot, id));
        } else NOTES.add("assign slot " + slot + " " + id + " refused: " + r);
    }

    private static void freshFrame() {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.getChat().clearMessages(true);
        if (mc.player != null) { mc.player.setYRot(0f); mc.player.setXRot(12f); }
    }

    private static void openWheelAndHover(String name, boolean wantLocked) {
        then(2, () -> { freshFrame(); RadialScreen.holdOpenForShots = true; RadialScreen.hoverSliceForShots = -1; RadialScreen.open(); });
        then(4, () -> {
            if (!(Minecraft.getInstance().screen instanceof RadialScreen w)) { NOTES.add(name + ": wheel did not open"); return; }
            int pick = -1;
            for (int i = 0; i < w.shotOptions().size(); i++) {
                if (w.shotLearned(i) != wantLocked) { if (pick < 0 || i == 1) pick = i; }
            }
            if (pick < 0) { NOTES.add(name + ": no " + (wantLocked ? "locked" : "learned") + " slice"); pick = 0; }
            RadialScreen.hoverSliceForShots = pick;
        });
        then(8, () -> freshFrame());
        shot(name);
        then(3, () -> {});
    }

    private static void closeWheel() {
        then(1, () -> {
            RadialScreen.hoverSliceForShots = -1;
            RadialScreen.holdOpenForShots = false;
            Minecraft.getInstance().setScreen(null);
        });
    }

    private static void loadoutShot(String name, int card) {
        then(2, () -> { freshFrame(); LoadoutScreenOpener.open(); });
        then(6, () -> {
            if (Minecraft.getInstance().screen instanceof LoadoutScreen s) {
                int[] c = s.shotCardCentre(Math.min(card, Math.max(0, s.shotCardCount() - 1)));
                if (c != null) { LoadoutScreen.shotMouseX = c[0]; LoadoutScreen.shotMouseY = c[1]; }
                else NOTES.add(name + ": no card to hover");
            } else NOTES.add(name + ": loadout screen did not open");
        });
        then(6, () -> {});
        shot(name);
        then(3, () -> {
            LoadoutScreen.shotMouseX = Integer.MIN_VALUE;
            LoadoutScreen.shotMouseY = Integer.MIN_VALUE;
            Minecraft.getInstance().setScreen(null);
        });
    }

    // ------------------------------------------------------------------ the script

    private static void build() {
        then(0, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.chatVisibility().set(ChatVisiblity.HIDDEN);
        });
        cmds(2, "gamemode survival", "time set day", "weather clear", "clear @s",
                "give @s minecraft:iron_sword", "give @s minecraft:bread 16", "give @s minecraft:torch 32",
                "give @s minecraft:oak_planks 64", "give @s minecraft:apple 5", "give @s minecraft:shield",
                "give @s minecraft:bow", "tp @s 0 -60 0 0 12", "bending awaken fire");
        then(10, () -> {});
        learnExcept(Element.FIRE, "fire_whip", Math.max(1, roots(Element.FIRE).size() - 2));
        then(30, () -> freshFrame());


        // b) switch toast
        then(60, () -> { freshFrame(); LoadoutClient.selectSlot(2); });
        then(3, () -> {});
        // The toast is timed by the wall clock and software GL frames are slow: re-arm it for the captured frame.
        then(0, () -> { BendingBarOverlay.showToast(state().loadout().activeId(state().effectiveBarElement())); pendingShot = "switch_toast"; });
        NOTES_AT_BUILD.add("switch_toast: slot switched by LoadoutClient.selectSlot(2); toast re-armed (showToast) in the captured frame because the toast is wall-clock timed");

        // c) stance
        then(80, () -> { freshFrame(); BendingInput.setStanceForShots(true); });
        then(4, () -> {});
        shot("stance");
        then(2, () -> BendingInput.setStanceForShots(false));

        // d) fire wheel
        openWheelAndHover("wheel_fire", false);
        closeWheel();
        openWheelAndHover("wheel_fire_locked", true);
        closeWheel();

        then(2, () -> {});
        // One fire family stays unlearned so loadout.jpg shows a locked card.
        learnExcept(Element.FIRE, "fire_whip", roots(Element.FIRE).size());
        then(30, () -> {});
        // a) real cast of the longest-cooldown learned fire ability, assigned to slot 0 when the bar has none >= 3 s
        then(2, () -> {
            BenderState st = state();
            if (st == null) { NOTES.add("no bender state"); return; }
            Ability best = null;
            for (Ability a : roots(Element.FIRE)) {
                if (st.hasLearned(a.id()) && (best == null || a.cooldownTicks() > best.cooldownTicks())) best = a;
            }
            if (best == null) { NOTES.add("bar_cooldown: no learned fire ability"); return; }
            if (!st.loadout().get(Element.FIRE, 0).equals(best.id())) {
                // Make sure it sits on the bar first (into the last slot), then SWAP it into slot 1
                // so no slot is left empty.
                if (st.loadout().indexOf(Element.FIRE, best.id()) < 0) assignLocalAndSend(st, 4, best.id());
                assignLocalAndSend(st, 0, best.id());
            }
            NOTES.add("bar_cooldown: ability " + best.id() + " cooldown " + best.cooldownTicks() + " ticks in slot 1");
            LoadoutClient.selectSlot(0);
        });
        then(60, () -> freshFrame());
        then(2, () -> {
            BenderState st = state();
            String id = st.loadout().activeId(st.effectiveBarElement());
            Net.sendToServer(new CUseAbilityPacket(id, 1.0f));
        });
        then(25, () -> {
            BenderState st = state();
            String id = st.loadout().activeId(st.effectiveBarElement());
            boolean real = st.cooldowns().remaining(id) > 0;
            if (!real) {
                int cd = Abilities.REGISTRY.get(id).map(Ability::cooldownTicks).orElse(200);
                st.cooldowns().set(id, Math.max(cd, 120));
                NOTES.add("bar_cooldown: cooldown set directly on the client state (the real cast did not start one)");
            } else NOTES.add("bar_cooldown: real cast, server cooldown synced, remaining " + st.cooldowns().remaining(id));
            freshFrame();
        });
        shot("bar_cooldown");
        then(2, () -> {});

        // e) water
        cmds(2, "bending awaken water");
        then(10, () -> {});
        learn(Element.WATER, Math.max(1, roots(Element.WATER).size() - 2));
        then(30, () -> {});
        openWheelAndHover("wheel_water", false);
        closeWheel();

        // f) loadout as a single-element water bender, then back to fire for variety
        cmds(2, "bending awaken fire");
        then(25, () -> {});
        loadoutShot("loadout", 1);

        // Avatar with all four elements
        cmds(2, "avatar grant @s", "avatar open @s water master", "avatar open @s earth master", "avatar open @s air master");
        then(10, () -> {});
        learn(Element.WATER, 4);
        learn(Element.EARTH, 5);
        learn(Element.AIR, 5);
        then(30, () -> {});
        loadoutShot("loadout_avatar", 2);

        // g) earth and air bars
        then(2, () -> { freshFrame(); LoadoutClient.selectBarElement(Element.EARTH); });
        then(40, () -> freshFrame());
        shot("bar_earth");
        then(30, () -> { LoadoutClient.selectBarElement(Element.AIR); });
        then(40, () -> freshFrame());
        shot("bar_air");

        // h) Alt+scroll in the Avatar State through the real handler (BendingInput.onScroll): the bar element must move on, client and server
        then(2, () -> {
            var mc = Minecraft.getInstance();
            var server = mc.getSingleplayerServer();
            if (server == null || mc.player == null) { NOTES.add("alt_scroll: no integrated server"); return; }
            var id = mc.player.getUUID();
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(id);
                if (sp == null) return;
                BenderData.of(sp).ifPresent(d -> d.state().avatar().setStateReadyAt(0)); // an earlier run left the day cooldown
                AvatarBending.LOGGER.info("[showcase] ui alt_scroll: Avatar State -> {}", com.avatarbending.avatar.AvatarState.tryEnter(sp, false));
            });
        });
        then(20, () -> {});
        then(2, () -> {
            BenderState st = state();
            Element before = st == null ? null : st.effectiveBarElement();
            boolean inState = st != null && st.avatar().inAvatarState();
            com.avatarbending.client.KeyBinds.MODIFIER.setDown(true);
            var ev = new net.minecraftforge.client.event.InputEvent.MouseScrollingEvent(-1.0, false, false, false, 0, 0);
            BendingInput.onScroll(ev);
            com.avatarbending.client.KeyBinds.MODIFIER.setDown(false);
            Element after = st == null ? null : st.effectiveBarElement();
            NOTES.add("alt_scroll: inAvatarState=" + inState + " canceled=" + ev.isCanceled() + " bar " + before + " -> " + after
                    + (before != null && before != after ? " OK" : " NOT SWITCHED"));
        });
        then(10, () -> {
            BenderState st = state();
            NOTES.add("alt_scroll: bar element 10 ticks later (client state after the server sync) " + (st == null ? null : st.effectiveBarElement()));
        });
        then(5, () -> finish());
    }

    // ------------------------------------------------------------------ driving

    private static void finish() {
        finished = true;
        try {
            com.google.gson.JsonObject s = new com.google.gson.JsonObject();
            s.addProperty("ok", error == null && !SAVED.isEmpty());
            s.addProperty("target", "ui");
            com.google.gson.JsonArray shots = new com.google.gson.JsonArray();
            SAVED.forEach(shots::add);
            s.add("shots", shots);
            com.google.gson.JsonArray notes = new com.google.gson.JsonArray();
            NOTES.forEach(notes::add);
            s.add("notes", notes);
            if (error != null) s.addProperty("error", error);
            Files.writeString(outDir.getParent().resolve("_status.json"),
                    new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(s));
        } catch (Exception e) {
            AvatarBending.LOGGER.error("[showcase] ui status", e);
        }
        AvatarBending.LOGGER.info("[showcase] ui shots saved: {} notes: {}", SAVED, NOTES);
        if (onDone != null) onDone.run();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!started || finished || event.phase != TickEvent.Phase.END) return;
        if (pendingShot != null) return;
        if (wait > 0) { wait--; return; }
        Step s = STEPS.poll();
        if (s == null) { finish(); return; }
        wait = s.ticks();
        try { s.run().run(); } catch (Exception e) {
            error = e.toString();
            AvatarBending.LOGGER.error("[showcase] ui step failed", e);
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (!started || event.phase != TickEvent.Phase.END || pendingShot == null) return;
        String name = pendingShot;
        pendingShot = null;
        Minecraft mc = Minecraft.getInstance();
        try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            img.writeToFile(outDir.resolve(name + ".png"));
            SAVED.add(name);
            AvatarBending.LOGGER.info("[showcase] ui shot {} ({}x{})", name, img.getWidth(), img.getHeight());
        } catch (Exception e) {
            error = e.toString();
            AvatarBending.LOGGER.error("[showcase] ui shot failed", e);
        }
    }
}
