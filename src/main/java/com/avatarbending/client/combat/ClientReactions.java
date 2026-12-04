package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.client.vfx.ClientVfxHandler;
import com.avatarbending.client.anim.NpcAnimDriver;
import com.avatarbending.core.combat.CleanVfx;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.combat.ReactionPhase;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Client end of {@code SReactionPacket} (SPEC 1.3): the phase each reacting body is in. Players and
 * NPC benders play the {@code react_*} clips; every body gets the pose transform in
 * {@link ReactionRenderer}. The knockdown slide kicks up flat beige and brown dust (at most
 * {@link CleanVfx#SLIDE_PUFFS_MAX} puffs), a broken trap bursts white. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientReactions {
    public static final ResourceLocation FLINCH_CLIP = new ResourceLocation(AvatarBending.MODID, "react_flinch");
    public static final ResourceLocation FALL_CLIP = new ResourceLocation(AvatarBending.MODID, "react_knockdown_fall");
    public static final ResourceLocation ROLL_CLIP = new ResourceLocation(AvatarBending.MODID, "react_ground_roll");
    public static final ResourceLocation GET_UP_CLIP = new ResourceLocation(AvatarBending.MODID, "react_get_up");
    private static final ResourceLocation VFX_ID = new ResourceLocation(AvatarBending.MODID, "hit_reaction");
    /** The slide drops a pair of puffs (light body, dark rim) every third tick: 4 pairs = 8 particles. */
    private static final int PUFF_EVERY_TICKS = 3;
    private static final int PUFF_PAIRS = CleanVfx.slidePuffs(8) / 2;

    /** What a client knows of one reacting body. */
    public record Entry(HitReaction kind, ReactionPhase phase, long startTick, int length) {}

    private static final Map<Integer, Entry> ENTRIES = new HashMap<>();
    private static final Map<Integer, Integer> PUFFS = new HashMap<>();

    private ClientReactions() {}

    public static Entry get(int entityId) { return ENTRIES.get(entityId); }

    /** The clip that goes with a phase, or null when the body just holds the previous one. */
    public static ResourceLocation clipFor(HitReaction kind, ReactionPhase phase) {
        return switch (phase) {
            case FLINCH, SKID -> FLINCH_CLIP;
            case AIRBORNE -> FALL_CLIP;
            case SLIDE -> ROLL_CLIP;
            case GETUP -> GET_UP_CLIP;
            default -> null; // DOWN keeps the roll clip's lying hold; TRAPPED and BREAKOUT have no clip
        };
    }

    public static void apply(int entityId, HitReaction kind, ReactionPhase phase, int ticks) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity entity = level.getEntity(entityId);
        Entry before = ENTRIES.get(entityId);
        if (phase == ReactionPhase.NONE) {
            ENTRIES.remove(entityId);
            PUFFS.remove(entityId);
            // after a knockdown the get-up clip has ended; drop the layer back to the vanilla pose
            if (before != null && (before.phase() == ReactionPhase.GETUP || before.phase() == ReactionPhase.DOWN)) {
                if (entity instanceof AbstractClientPlayer player) PlayerAnimDriver.recoverToNeutral(player);
                else if (entity instanceof NpcBenderEntity) NpcAnimDriver.play(entityId, "");
            }
            return;
        }
        ENTRIES.put(entityId, new Entry(kind, phase, level.getGameTime(), ticks));
        if (phase == ReactionPhase.SLIDE) PUFFS.put(entityId, 0);
        if (phase == ReactionPhase.BREAKOUT && entity != null) breakOutBurst(level, entity);
        ResourceLocation clip = clipFor(kind, phase);
        if (clip == null || entity == null) return;
        if (entity instanceof AbstractClientPlayer player) PlayerAnimDriver.play(player, clip, false);
        else if (entity instanceof NpcBenderEntity) NpcAnimDriver.play(entityId, clip.toString());
    }

    /** The 12-tick white burst of a broken trap: the body flashes white and a starburst pops. */
    private static void breakOutBurst(ClientLevel level, Entity entity) {
        ClientImpact.flash(level, entity.getId(), 3);
        Vec3 centre = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        VfxSpec spec = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.sphere(centre, 0.4f).sprite(VfxSprite.FLASH.id())
                        .ramp(VfxRamp.CLASH_FLASH).count(CleanVfx.sparkCount(4)).lifetime(12).scale(1.6f)
                        .speed(0.05f).emissive(1f))
                .build();
        ClientVfxHandler.play(-1, VFX_ID, spec, false);
    }

    private static void slideDust(Entity entity) {
        Vec3 at = entity.position().add(0, 0.15, 0);
        CleanVfx.PuffSpec body = CleanVfx.dustPuff(1.5f, 24);
        CleanVfx.PuffSpec rim = CleanVfx.dustPuff(1.0f, 18);
        VfxSpec spec = VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(at).radius(0.25f).sprite(VfxSprite.DUST.id())
                        .ramp(VfxRamp.DUST_LIGHT).count(1).lifetime(body.lifetime()).scale(body.size())
                        .speed(0.02f).turbulence(0f).emissive(0f))
                .emitter(VfxSpec.Emitter.point(at).radius(0.35f).sprite(VfxSprite.DUST.id())
                        .ramp(VfxRamp.DUST_DARK).count(1).lifetime(rim.lifetime()).scale(rim.size())
                        .speed(0.03f).turbulence(0f).emissive(0f))
                .build();
        ClientVfxHandler.play(-1, VFX_ID, spec, false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ENTRIES.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) { ENTRIES.clear(); PUFFS.clear(); return; }
        for (Iterator<Map.Entry<Integer, Entry>> it = ENTRIES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Entry> e = it.next();
            Entity entity = level.getEntity(e.getKey());
            if (entity == null || !entity.isAlive()) {
                it.remove();
                PUFFS.remove(e.getKey());
                continue;
            }
            Entry entry = e.getValue();
            if (entry.phase() != ReactionPhase.SLIDE) continue;
            int pairs = PUFFS.getOrDefault(e.getKey(), PUFF_PAIRS);
            long age = level.getGameTime() - entry.startTick();
            if (pairs < PUFF_PAIRS && age % PUFF_EVERY_TICKS == 0) {
                slideDust(entity);
                PUFFS.put(e.getKey(), pairs + 1);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ENTRIES.clear();
        PUFFS.clear();
    }
}
