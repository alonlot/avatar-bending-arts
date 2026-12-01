package com.avatarbending.core.air.bending;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.air.AirCapability;
import com.avatarbending.core.air.AirChiSampler;
import com.avatarbending.core.air.AirClothingHandler;
import com.avatarbending.core.air.AirCombat;
import com.avatarbending.core.air.AirData;
import com.avatarbending.core.air.AirEncounters;
import com.avatarbending.core.air.SpiritualAwareness;
import com.avatarbending.core.air.SpiritualAwarenessHandler;
import com.avatarbending.core.air.StaffFocus;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.item.air.AirFocus;
import com.avatarbending.item.air.BisonWhistleItem;
import com.avatarbending.item.air.FruitPieItem;
import com.avatarbending.sound.AirCues;
import com.avatarbending.world.air.AirTempleHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Optional;

/**
 * The ONE place Plan 4B names Plan 4A and Plan 4C types (ruling R4B-PREREQ). If their names drift,
 * only this file changes. MC-aware adapter (like core/fire/FireDamage). Every hook is server-side.
 *
 * <p>The temple hooks (blocks, airball, scooter witness, chimes) delegate to the world lane's
 * {@link AirTempleHooks} and {@link WindChimesBlock}; there are no seams left.
 */
public final class AirLinks {
    /** 4C's straw/door classification (ruling R4B-SPIRAL); mapped by name onto AirTempleHooks.AirHit. */
    public enum Hit { GUST, SUSTAINED, SPIRAL }
    public enum FocusStat { RANGE, RADIUS, DAMAGE }
    /** A sound beat of an ability; same names as {@link AirCueTable.Beat}. */
    public enum Phase { WINDUP, RELEASE, IMPACT, LOOP, PULSE }

    private AirLinks() {}

    // ---- Plan 4A Tasks 1-3: attachment (R-SPIRIT) ----

    public static float attachment(Player player) {
        return AirData.of(player).resolve().map(d -> d.state().getAttachment()).orElse(0f);
    }

    /** Raises attachment (Yangchen's cost). Clamped by AirState; synced to the owner. */
    public static void addAttachment(ServerPlayer player, float amount) {
        AirData.of(player).ifPresent(d -> d.state().setAttachment(d.state().getAttachment() + amount));
        if (player.connection != null) AirCapability.sync(player);
    }

    /** R-FLIGHT via 4A Tasks 3 and 7: zero attachment in every canon sense. */
    public static boolean canFlyUnassisted(Player player) {
        return AirData.of(player).resolve().map(d -> SpiritualAwareness.canFlyUnassisted(d.state(),
                SpiritualAwarenessHandler.carriedUnits(player),
                SpiritualAwarenessHandler.storedUnits(player))).orElse(false);
    }

    /** 4A Task 11's glider flag. */
    public static boolean isGliding(Player player) {
        return AirData.of(player).resolve().map(d -> d.state().isGliding()).orElse(false);
    }

    // ---- Plan 4A Tasks 4 and 6: chi (R-CHIWIRE) ----

    public static float chiConditions(Player player) { return AirChiSampler.multiplier(player); }

    public static float clothingChiRegen(Player player) { return AirClothingHandler.bonusFor(player).chiRegen(); }

    // ---- Plan 4A Tasks 5, 8-10: combat, focus, encounters, items ----

    /** 4A AirCombat (batch-3 fix M2): an offensive cast ends the "passive" reed state. */
    public static void markAttacked(ServerPlayer bender) { AirCombat.markAttacked(bender); }

    public static float focus(LivingEntity entity, FocusStat stat) {
        return AirFocus.multiplier(entity, StaffFocus.Stat.valueOf(stat.name()));
    }

    /** An airbender staff or mechanist's glider in either hand (spec 3: the narrow profile). */
    public static boolean holdsStaff(LivingEntity entity) { return StaffFocus.isStaff(AirFocus.kindFor(entity)); }

    /** "People unused to fighting air" - call on every air hit on a living target. */
    public static void onHitLiving(ServerPlayer bender, LivingEntity target) { AirEncounters.onAirAbilityHit(bender, target); }

    public static boolean holdsWhistle(Player p) {
        return p.getMainHandItem().getItem() instanceof BisonWhistleItem
                || p.getOffhandItem().getItem() instanceof BisonWhistleItem;
    }

    public static int blowWhistle(ServerPlayer p, double range) { return BisonWhistleItem.blow(p, range); }

    public static boolean isFruitPie(ItemStack stack) { return stack.getItem() instanceof FruitPieItem; }

    // ---- Plan 4C Task 9: temple hooks (called after 4B's own validation) ----

    /** AirTempleHooks.onAirHitsBlock (doors, straw, bells, gate panels). True when a mechanism consumed the hit. */
    public static boolean templeBlock(ServerLevel level, BlockPos pos, ServerPlayer bender, float power, Hit kind, Vec3 dir) {
        return AirTempleHooks.onAirHitsBlock(level, pos, bender, power, AirTempleHooks.AirHit.valueOf(kind.name()), dir);
    }

    /** AirTempleHooks.onAirHitsEntity (the airball). True when a mechanism took the push. */
    public static boolean templeEntity(Entity target, Vec3 impulse, ServerPlayer bender) {
        return AirTempleHooks.onAirHitsEntity(target, impulse, bender);
    }

    /** The invention path (spec 4 stage 2): call every 10 ticks while the scooter is ridden. */
    public static boolean scooterActive(ServerPlayer rider) {
        return AirTempleHooks.onAirScooterActive(rider);
    }

    /** Every wind chime within {@code r} horizontally / 4 vertically of {@code centre}. */
    public static java.util.List<BlockPos> chimesNear(ServerLevel level, BlockPos centre, int r) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-r, -4, -r), centre.offset(r, 4, r))) {
            if (level.getBlockState(p).getBlock() instanceof WindChimesBlock) out.add(p.immutable());
        }
        return out;
    }

    /** Rings every wind chime within {@code r} horizontally / 4 vertically; returns how many rang. */
    public static int ringChimesNear(ServerLevel level, BlockPos centre, int r, ServerPlayer bender) {
        int rang = 0;
        for (BlockPos p : chimesNear(level, centre, r)) {
            if (WindChimesBlock.ringByAir(level, p, bender)) rang++;
        }
        return rang;
    }

    // ---- Sound (ruling R-SOUND-4B: 4B's own AirCueTable) ----

    /**
     * The cue for {@code phase} of {@code abilityId} (its own row, else its family root's
     * {@code familyId}), or the beat's vanilla fallback when the table has none - never silent.
     */
    public static SoundCue cueFor(String abilityId, String familyId, Phase phase) {
        AirCueTable.Beat beat = AirCueTable.Beat.valueOf(phase.name());
        Optional<String> name = AirCueTable.beatCue(abilityId, familyId, beat);
        return name.flatMap(AirCueTable::cue).orElseGet(() -> AirCueTable.fallback(beat));
    }

    /** Plays {@link #cueFor} at {@code at} for everyone nearby. Server side; a client level plays nothing. */
    public static void playCue(Level level, Vec3 at, String abilityId, String familyId, Phase phase) {
        if (level.isClientSide()) return;
        AirCues.play(level, at, cueFor(abilityId, familyId, phase), SoundSource.PLAYERS);
    }

    /**
     * The LOOP cue a travelling current of {@code abilityId} hums while it flies (Air Ball's
     * flight loop), or empty when neither the id nor its family has its own loop row: a current
     * without one is a single release whoosh, never the vanilla loop stand-in.
     */
    public static Optional<String> flightLoopCue(String abilityId) {
        return AirCueTable.beatCue(abilityId, familyOf(abilityId), AirCueTable.Beat.LOOP);
    }

    /** The family root of a registered id (itself for a root or an unknown id). */
    public static String familyOf(String abilityId) {
        return Abilities.REGISTRY.familyRoot(abilityId).map(Ability::id).orElse(abilityId);
    }

    /** Lower-case path of an id, for logs. */
    public static String path(String id) { return id.substring(id.indexOf(':') + 1).toLowerCase(Locale.ROOT); }
}
