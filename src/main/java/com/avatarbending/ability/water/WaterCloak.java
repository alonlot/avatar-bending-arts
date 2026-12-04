package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterCloakRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterCloakConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #6 Water Cloak (Adept). Canon: <i>water cloak</i>; <i>octopus form</i>; <i>multiple water
 * whips</i>; <i>water rope</i>; <i>crushing grip of seas</i>.
 * <ul>
 *   <li>L: the cloak - water (the held mass, or up to two real source blocks drawn out of the world)
 *       climbs the back and grows two tentacle arms that auto-parry projectiles and grab hostiles
 *       ({@link WaterCloakConstruct}).</li>
 *   <li>R: octopus form - six tendrils striking and intercepting independently (turns a live cloak,
 *       or forms one).</li>
 *   <li>shift: freeze the tendril tips into ice spears mid-swing (an instant phase change of the live
 *       cloak; forms one first if there is none). The freeze is audible (spec 7).</li>
 * </ul>
 * All three are presses. Animation (spec): both arms circle overhead and down, water climbing the
 * back and settling across the shoulder blades; the tendrils track the elbows and shoulders, not the
 * hands, so the bender can keep a guard while six arms work. Katara against Azula in the Crystal
 * Catacombs; Ming-Hua's variant grows the arms straight out of the torso. Pose reference WA-3 (arms
 * overhead) to WA-7 / WA-8 (partial); clips in {@link WaterAnimations}.
 */
public final class WaterCloak extends WaterAbility {
    public static final Spec CLOAK = new Spec("water_cloak", AbilityVariant.PRIMARY, 14f, 60, WaterPhase.LIQUID);
    public static final Spec OCTOPUS = new Spec("water_cloak_octopus", AbilityVariant.MODIFIER, 20f, 100, WaterPhase.LIQUID);
    public static final Spec ICE_SPEARS = new Spec("water_cloak_ice_spears", AbilityVariant.SHIFT, 8f, 40, WaterPhase.ICE);
    static final String FAMILY = "water_cloak";
    /** Source blocks a cloak draws when nothing is held. */
    public static final int DRAW_BLOCKS = 2;

    public WaterCloak(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new WaterCloak(CLOAK), new WaterCloak(OCTOPUS), new WaterCloak(ICE_SPEARS));
    }

    @Override
    public boolean usesCharge() { return false; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        List<WaterCloakConstruct> existing = WaterConstructs.ownedBy(player, WaterCloakConstruct.class);
        WaterCloakConstruct cloak = existing.isEmpty() ? null : existing.get(0);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.8f);
        switch (variant()) {
            case PRIMARY -> {
                if (cloak != null) cloak.discard();
                spawn(this, ctx, power, false);
            }
            case MODIFIER -> {
                if (cloak != null) cloak.becomeOctopus();
                else spawn(this, ctx, power, true);
            }
            case SHIFT -> {
                if (cloak == null) cloak = spawn(this, ctx, power, false);
                cloak.freezeTips();
                WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.9f);
            }
        }
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.8f);
    }

    private static WaterCloakConstruct spawn(WaterAbility self, AbilityContext ctx, WaterCast.Power power, boolean octopus) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 shoulders = WaterCloakConstruct.toWorld(player, new com.avatarbending.core.water.WaterCloakRules.Point(0, 1.15, -0.3));
        // The water is moved, not made (master 5.4): the held mass, else real source blocks.
        WaterMassConstruct held = WaterConstructs.heldMass(player);
        if (held != null && held.phase() != WaterPhase.ICE) {
            ctx.vfx().play(StreamTheWaterVfx.draw(held.position(), shoulders, held.size()));
            held.discard();
        } else {
            // One ribbon per block, from the block the cloak takes to the bender's hands.
            WaterSourceDraw.playBlocks(self, player, DRAW_BLOCKS);
            for (int i = 0; i < DRAW_BLOCKS; i++) {
                BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
                if (source == null || !WaterWorldEdit.drawSource(level, player, source,
                        StreamTheWater.faceToward(player, source), WaterWorldEdit.budget(1))) break;
            }
        }
        ctx.vfx().play(WaterCloakVfx.climb(player.position().add(0, 0.1, 0), shoulders));
        float size = Math.max(0.5f, Math.min(1.2f, 0.6f * power.scale()));
        WaterCloakConstruct cloak = WaterConstruct.spawnFor(level, WaterEntities.WATER_CLOAK.get(), player,
                ctx.abilityId(), shoulders.subtract(0, size * 0.5, 0), WaterCloakRules.LIFE_TICKS, WaterPhase.LIQUID, size);
        cloak.setup(octopus, power.damage(1f));
        return cloak;
    }
}
