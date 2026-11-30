package com.avatarbending.npc;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.common.util.FakePlayer;

/**
 * The NPC's hands in the cast path (spec 1.2, ruling N-1). A {@link FakePlayer} that shares the
 * NPC's UUID (so a construct's {@code isOwner} UUID check excludes the NPC body) and the NPC's
 * entity id (so {@code TRACKING_ENTITY_AND_SELF} packets reach every player tracking the NPC, and
 * the client resolves the caster id to the NPC). Never added to the level or the player list and
 * never ticked; its connection is Forge's no-op handler.
 */
public final class NpcCasterProxy extends FakePlayer {
    private final NpcBenderEntity body;

    NpcCasterProxy(ServerLevel level, NpcBenderEntity body) {
        super(level, new GameProfile(body.getUUID(), "npc_bender"));
        this.body = body;
        setId(body.getId());
        syncFromBody();
    }

    public NpcBenderEntity body() { return body; }

    /** Copies the body's pose and gear so the ability sees the NPC's eyes, aim and hands. */
    public void syncFromBody() {
        if (getId() != body.getId()) setId(body.getId());
        moveTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), body.getXRot());
        setYHeadRot(body.getYHeadRot());
        yBodyRot = body.yBodyRot;
        xRotO = body.xRotO;
        yRotO = body.yRotO;
        yHeadRotO = body.yHeadRotO;
        setOnGround(body.onGround());
        setDeltaMovement(body.getDeltaMovement());
        setShiftKeyDown(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setItemSlot(slot, body.getItemBySlot(slot).copy());
        }
        setHealth(Math.max(1f, body.getHealth()));
    }
}
