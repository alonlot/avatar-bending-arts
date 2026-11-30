package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The recorder's own channel (dev tooling, kept out of the shipped jar with the rest of this
 * package, so it never touches {@code Net}'s packet ids). Accepts a peer without it.
 *
 * <ul>
 *   <li>{@link Start} S2C: {@code /bending showcase <target>} validated the target; the client
 *       director plays its roster.</li>
 *   <li>{@link Stage} C2S: reset the arena and stage the caster for take {@code index}.</li>
 *   <li>{@link Staged} C2S reply: where the caster stands (or why staging failed).</li>
 *   <li>{@link Finish} C2S: the roster is done; leave a clean arena.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ShowcaseNet {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AvatarBending.MODID, "showcase"),
            () -> PROTOCOL, NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));

    private ShowcaseNet() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            int id = 0;
            CHANNEL.registerMessage(id++, Start.class, Start::encode, Start::decode, Start::handle,
                    Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            CHANNEL.registerMessage(id++, Stage.class, Stage::encode, Stage::decode, Stage::handle,
                    Optional.of(NetworkDirection.PLAY_TO_SERVER));
            CHANNEL.registerMessage(id++, Staged.class, Staged::encode, Staged::decode, Staged::handle,
                    Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            CHANNEL.registerMessage(id++, Finish.class, Finish::encode, Finish::decode, Finish::handle,
                    Optional.of(NetworkDirection.PLAY_TO_SERVER));
        });
    }

    /** Op level 2, like every {@code /bending} command; staging rebuilds part of the world. */
    static boolean mayDirect(ServerPlayer player) {
        return player != null && player.hasPermissions(2);
    }

    public record Start(String target) {
        static void encode(Start m, FriendlyByteBuf buf) { buf.writeUtf(m.target, 256); }
        static Start decode(FriendlyByteBuf buf) { return new Start(buf.readUtf(256)); }
        static void handle(Start m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.avatarbending.showcase.client.ShowcaseDirector.start(m.target)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Stage(int index, String target) {
        static void encode(Stage m, FriendlyByteBuf buf) { buf.writeVarInt(m.index); buf.writeUtf(m.target, 256); }
        static Stage decode(FriendlyByteBuf buf) { return new Stage(buf.readVarInt(), buf.readUtf(256)); }
        static void handle(Stage m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (!mayDirect(player)) return;
                List<ShowcaseRoster.Take> takes = ShowcaseRoster.build(Abilities.REGISTRY, m.target);
                Staged reply;
                if (m.index < 0 || m.index >= takes.size()) {
                    reply = Staged.failed(m.index, "no take " + m.index + " for " + m.target);
                } else if (!ShowcaseStage.allowedIn(player.serverLevel())) {
                    reply = Staged.failed(m.index, "the showcase arena needs a superflat overworld");
                } else {
                    try {
                        ShowcaseStage.Placement p = ShowcaseStage.stage(player, takes.get(m.index));
                        reply = new Staged(m.index, true, "", p.x(), p.y(), p.z(), p.yaw(), p.pitch());
                    } catch (RuntimeException e) {
                        AvatarBending.LOGGER.error("Showcase staging failed", e);
                        reply = Staged.failed(m.index, e.toString());
                    }
                }
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), reply);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record Staged(int index, boolean ok, String error, double x, double y, double z, float yaw, float pitch) {
        static Staged failed(int index, String error) { return new Staged(index, false, error, 0, 0, 0, 0, 0); }
        static void encode(Staged m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.index);
            buf.writeBoolean(m.ok);
            buf.writeUtf(m.error, 1024);
            buf.writeDouble(m.x);
            buf.writeDouble(m.y);
            buf.writeDouble(m.z);
            buf.writeFloat(m.yaw);
            buf.writeFloat(m.pitch);
        }
        static Staged decode(FriendlyByteBuf buf) {
            return new Staged(buf.readVarInt(), buf.readBoolean(), buf.readUtf(1024), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat());
        }
        static void handle(Staged m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.avatarbending.showcase.client.ShowcaseDirector.staged(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Finish(boolean unused) {
        static void encode(Finish m, FriendlyByteBuf buf) { buf.writeBoolean(m.unused); }
        static Finish decode(FriendlyByteBuf buf) { return new Finish(buf.readBoolean()); }
        static void handle(Finish m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (!mayDirect(player)) return;
                if (ShowcaseStage.allowedIn(player.serverLevel())) ShowcaseStage.finish(player);
                player.sendSystemMessage(Component.literal("Showcase finished"));
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
