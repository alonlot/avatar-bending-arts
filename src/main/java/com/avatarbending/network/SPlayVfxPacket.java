package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: play this {@link VfxSpec}, cast by {@code casterId} using {@code abilityId}.
 * This is the whole VfxSpec seam (Plan 1B's Amendment 1) - the wire only ever carries a
 * description of *what* effect to play (emitters with base particle counts, ribbons with their
 * control points, heat sources) plus who cast it and with what ability - never quality-scaled
 * particle counts, ribbon segment counts or post-chain uniforms. Those are decided per-viewer,
 * client-side, by {@code ClientVfxHandler} consulting {@code VfxConfig}/{@code VfxQuality} - deliberately never
 * touched here or by the sender, since a dedicated server must never load those client-only
 * rendering classes, and quality is a per-viewer client setting the server has no business
 * deciding for anyone.
 *
 * <p><b>R-1 review finding:</b> this packet used to carry only {@code VfxSpec spec} - no caster,
 * no ability id - making it anonymous: the client could not resolve who cast the effect (blocking
 * Plan 1C, which needs exactly this to trigger a remote player's animation clip) and nothing
 * about the cast could be addressed after the fact. {@code casterId} and {@code abilityId} live
 * here, on the packet, rather than inside {@link VfxSpec}, since every effect of every ability
 * needs this same metadata and none of them should have to carry it themselves.
 * {@link ServerVfxEmitter} populates both server-side, from the {@code AbilityContext} that
 * constructed it, so no {@code ServerAbility} has to remember to.
 *
 * <p>Direction is pinned to {@code PLAY_TO_CLIENT} in {@code Net.register()} - a modified client
 * sending this to a dedicated server must never reach {@code ClientVfxHandler}, since that class
 * touches client-only particle/ribbon/post-chain types. The {@code Dist.CLIENT} gate in
 * {@link #handle} is kept as a second, independent guard, matching the pattern
 * {@code SSyncBenderPacket}/{@code ClientSyncHandler} already established in this project.
 *
 * <p>The spec itself is written by {@link VfxSpecCodec} - the one codec for every effect (Plan 1D
 * task F3, ruling R-VFX): there is no per-effect type tag here any more, so a new ability's look
 * never edits this packet. Decoding is bounded there (list caps, finite floats, clamped counts).
 *
 * @param casterId  the caster's {@code Entity.getId()}, so the client can resolve
 *                  {@code level.getEntity(casterId)} and follow/address the real entity instead
 *                  of a frozen world-space snapshot.
 * @param abilityId which ability produced this effect.
 * @param castStart true only for a spec the CASTING PLAYER'S emitter ({@link ServerVfxEmitter#play})
 *                  sent at the moment of the cast (while {@code AbilityCaster.tryCast} is running
 *                  the ability's {@code execute}; a later play from a channelled ability is false): the client animation hook (Plan 1C's
 *                  {@code CastAnimations.onCast}) treats it as the start of the cast (release
 *                  clip, strike delay). False for anything an entity emits later
 *                  ({@link EntityVfxEmitter}: a fireball's impact or fizzle), which must never
 *                  restart the caster's release clip (ruling R29). A single boolean, so the
 *                  decoder has nothing to bound.
 */
public record SPlayVfxPacket(int casterId, ResourceLocation abilityId, VfxSpec spec, boolean castStart) {

    /**
     * The packet the casting PLAYER'S emitter sends. {@code castWindowOpen} is whether the player is
     * inside their cast right now ({@code AnimationSync.isCastWindowOpen}): only then is it the cast
     * start (m1). Package-private so a unit test can pin both states without a server.
     */
    static SPlayVfxPacket fromPlayer(int casterId, ResourceLocation abilityId, VfxSpec spec,
                                     boolean castWindowOpen) {
        return new SPlayVfxPacket(casterId, abilityId, spec, castWindowOpen);
    }

    /** The packet an ENTITY's (construct) emitter sends: never a cast start (R29). */
    static SPlayVfxPacket fromEntity(int anchorId, ResourceLocation abilityId, VfxSpec spec) {
        return new SPlayVfxPacket(anchorId, abilityId, spec, false);
    }

    public static void encode(SPlayVfxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.casterId());
        buf.writeResourceLocation(msg.abilityId());
        VfxSpecCodec.write(buf, msg.spec());
        buf.writeBoolean(msg.castStart());
    }

    public static SPlayVfxPacket decode(FriendlyByteBuf buf) {
        int casterId = buf.readVarInt();
        ResourceLocation abilityId = buf.readResourceLocation();
        VfxSpec spec = VfxSpecCodec.read(buf);
        return new SPlayVfxPacket(casterId, abilityId, spec, buf.readBoolean());
    }

    public static void handle(SPlayVfxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.vfx.ClientVfxHandler.play(
                                msg.casterId(), msg.abilityId(), msg.spec(), msg.castStart())));
        ctx.get().setPacketHandled(true);
    }
}
