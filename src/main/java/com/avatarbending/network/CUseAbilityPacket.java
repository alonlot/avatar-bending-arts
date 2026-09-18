package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: "I want to fire this ability." Everything is re-checked server side. */
public record CUseAbilityPacket(String abilityId, float charge) {

    public static void encode(CUseAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
        buf.writeFloat(msg.charge());
    }

    public static CUseAbilityPacket decode(FriendlyByteBuf buf) {
        return new CUseAbilityPacket(buf.readUtf(128), buf.readFloat());
    }

    public static void handle(CUseAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            BenderData.of(player).ifPresent(data -> {
                BenderState state = data.state();

                if (!state.getElement().isBender()) return;
                if (!state.hasLearned(msg.abilityId())) return;
                if (!state.cooldowns().isReady(msg.abilityId())) return;

                var maybe = Abilities.REGISTRY.get(msg.abilityId());
                if (maybe.isEmpty()) return;
                if (!(maybe.get() instanceof ServerAbility ability)) return;
                if (ability.element() != state.getElement()) return;
                if (!state.getTier().allows(ability.requiredTier())) return;

                float rawCharge = Float.isFinite(msg.charge()) ? msg.charge() : 0f;
                float charge = Math.max(0f, Math.min(1f, rawCharge));
                float cost = ability.chiCost() * (1f + charge);
                if (!state.chi().spend(cost)) return;

                state.cooldowns().set(ability.id(), ability.cooldownTicks());
                ability.execute(new AbilityContext(player, state, charge,
                        new ResourceLocation(ability.id())));
                BenderCapability.sync(player);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
