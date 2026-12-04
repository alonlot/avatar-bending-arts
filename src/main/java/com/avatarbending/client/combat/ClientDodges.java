package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.anim.NpcAnimDriver;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.client.vfx.ClientVfxHandler;
import com.avatarbending.core.combat.CleanVfx;
import com.avatarbending.core.combat.dodge.DodgeKind;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Client end of {@code SDodgePacket} (SPEC 1.6): plays the dodge clip on the body (players and NPC
 * benders) and adds the effect. A ground dodge kicks up flat beige and brown dust at the feet (at most
 * {@link CleanVfx#DODGE_PUFFS_MAX} puffs); an air dodge draws a short white air stroke along the move.
 * Client thread only.
 */
public final class ClientDodges {
    private static final ResourceLocation VFX_ID = new ResourceLocation(AvatarBending.MODID, "dodge");

    private ClientDodges() {}

    public static ResourceLocation clipOf(DodgeKind kind) {
        return new ResourceLocation(AvatarBending.MODID, kind.clip());
    }

    public static void apply(int entityId, DodgeKind kind, float dirX, float dirZ) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity entity = level.getEntity(entityId);
        if (entity == null) return;
        ResourceLocation clip = clipOf(kind);
        if (entity instanceof AbstractClientPlayer player) PlayerAnimDriver.play(player, clip, false);
        else if (entity instanceof NpcBenderEntity) NpcAnimDriver.play(entityId, clip.toString());
        Vec3 dir = new Vec3(dirX, 0, dirZ);
        ClientVfxHandler.play(-1, VFX_ID, kind.isAir() ? airStroke(entity, dir) : dust(entity), false);
    }

    /** Two pairs of flat puffs (light body, dark rim) at the feet: {@link CleanVfx#DODGE_PUFFS_MAX} particles. */
    static VfxSpec dust(Entity entity) {
        Vec3 at = entity.position().add(0, 0.12, 0);
        int pairs = CleanVfx.dodgePuffs(4) / 2;
        CleanVfx.PuffSpec body = CleanVfx.dustPuff(1.1f, 16);
        CleanVfx.PuffSpec rim = CleanVfx.dustPuff(0.8f, 12);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(at).radius(0.25f).sprite(VfxSprite.DUST.id())
                        .ramp(VfxRamp.DUST_LIGHT).count(pairs).lifetime(body.lifetime()).scale(body.size())
                        .speed(0.03f).turbulence(0f).emissive(0f))
                .emitter(VfxSpec.Emitter.point(at).radius(0.3f).sprite(VfxSprite.DUST.id())
                        .ramp(VfxRamp.DUST_DARK).count(pairs).lifetime(rim.lifetime()).scale(rim.size())
                        .speed(0.04f).turbulence(0f).emissive(0f))
                .build();
    }

    /** A short white stroke of wind behind the body (3 ticks), along the move (up for a leap). */
    static VfxSpec airStroke(Entity entity, Vec3 dir) {
        Vec3 centre = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        Vec3 along = dir.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : dir.scale(-1);
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(centre, along, 12f).sprite(VfxSprite.WIND.id())
                        .ramp(VfxRamp.CLASH_FLASH).count(CleanVfx.sparkCount(3))
                        .lifetime(CleanVfx.airStrokeLife(3)).scale(1.4f).speed(0.35f).turbulence(0f).emissive(0.6f))
                .build();
    }
}
