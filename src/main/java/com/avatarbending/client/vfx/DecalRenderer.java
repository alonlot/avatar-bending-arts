package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.client.vfx.VfxDrawQueue.Style;
import com.avatarbending.primitive.DecalKind;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.primitive.vfx.DecalMath;
import com.avatarbending.primitive.vfx.MeshSink;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Marks on blocks: scorch for fire (glowing like embers while it cools), frost, wet, cracks for the
 * other elements later. A decal is projected onto the face it hit (normal snapped to the nearest
 * axis), split per block so a big scorch lies across neighbouring faces and is clipped at their
 * edges, and only drawn on faces that are really exposed. Fades out over the end of its life
 * ({@link DecalMath}); at most {@link #MAX_DECALS} exist, the oldest go first. Off with the
 * viewer's "decals" setting. Client only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class DecalRenderer {

    public static final int MAX_DECALS = 96;

    private record Piece(double[] corners, float[] uvs) {}

    private static final class Live {
        final DecalKind kind;
        final int lifetime;
        final List<Piece> pieces;
        int age;

        Live(DecalKind kind, int lifetime, List<Piece> pieces) {
            this.kind = kind;
            this.lifetime = lifetime;
            this.pieces = pieces;
        }
    }

    private static final Deque<Live> LIVE = new ArrayDeque<>();

    private DecalRenderer() {}

    /** Places a decal from a spec (one-shot play). */
    public static void add(VfxSpec.Decal d) {
        if (!VfxConfig.decals()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Vec3 n = d.normal();
        if (n.lengthSqr() < 1e-9) return;
        Direction face = Direction.getNearest(n.x, n.y, n.z);
        Vec3 p = d.position();
        // The block whose face was hit: a hair behind the surface point.
        BlockPos hit = BlockPos.containing(p.x - face.getStepX() * 0.01, p.y - face.getStepY() * 0.01,
                p.z - face.getStepZ() * 0.01);
        Direction.Axis axis = face.getAxis();
        double plane = (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0) + hit.get(axis)
                + face.getAxisDirection().getStep() * DecalMath.LIFT;
        double ca = axis == Direction.Axis.X ? p.z : p.x;
        double cb = axis == Direction.Axis.Y ? p.z : p.y;
        double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        double half = d.halfSize();
        List<Piece> pieces = new ArrayList<>();
        float[] uv = new float[2];
        for (DecalMath.Tile t : DecalMath.tiles(ca, cb, DecalMath.coverHalf(half, angle))) {
            BlockPos cell = cellPos(axis, t.cellA(), t.cellB(), hit.get(axis));
            if (!exposed(level, cell, face)) continue;
            double[] corners = new double[12];
            float[] uvs = new float[8];
            double[][] ab = {{t.a0(), t.b0()}, {t.a1(), t.b0()}, {t.a1(), t.b1()}, {t.a0(), t.b1()}};
            for (int i = 0; i < 4; i++) {
                world(axis, ab[i][0], ab[i][1], plane, corners, i);
                DecalMath.uv(ab[i][0], ab[i][1], ca, cb, half, angle, uv);
                uvs[i * 2] = uv[0];
                uvs[i * 2 + 1] = uv[1];
            }
            pieces.add(new Piece(corners, uvs));
        }
        if (pieces.isEmpty()) return;
        while (LIVE.size() >= MAX_DECALS) LIVE.pollFirst();
        LIVE.addLast(new Live(d.kind(), d.lifetimeTicks(), pieces));
    }

    private static BlockPos cellPos(Direction.Axis axis, int a, int b, int normalCoord) {
        return switch (axis) {
            case X -> new BlockPos(normalCoord, b, a);
            case Y -> new BlockPos(a, normalCoord, b);
            case Z -> new BlockPos(a, b, normalCoord);
        };
    }

    private static void world(Direction.Axis axis, double a, double b, double plane, double[] out, int i) {
        switch (axis) {
            case X -> { out[i * 3] = plane; out[i * 3 + 1] = b; out[i * 3 + 2] = a; }
            case Y -> { out[i * 3] = a; out[i * 3 + 1] = plane; out[i * 3 + 2] = b; }
            case Z -> { out[i * 3] = a; out[i * 3 + 1] = b; out[i * 3 + 2] = plane; }
        }
    }

    /** A solid face with open space in front of it. */
    private static boolean exposed(ClientLevel level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.isFaceSturdy(level, pos, face)) return false;
        BlockPos front = pos.relative(face);
        BlockState in = level.getBlockState(front);
        return !in.isSolidRender(level, front);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LIVE.clear();
            return;
        }
        if (mc.isPaused()) return;
        Iterator<Live> it = LIVE.iterator();
        while (it.hasNext()) {
            Live l = it.next();
            if (++l.age >= l.lifetime) it.remove();
        }
    }

    public static void clearAll() {
        LIVE.clear();
    }

    /** A dull orange: the faint ember rim of a char. */
    private static final float[] DULL_EMBER = {0.75f, 0.28f, 0.07f};
    private static final double CHAR_GLOW_TICKS = 30;

    private static float charGlow(double age) {
        return age >= CHAR_GLOW_TICKS ? 0f : (float) (1.0 - age / CHAR_GLOW_TICKS);
    }

    /**
     * A heated spot, painted over the stone (opaque-ish, so it never washes out to white): a
     * red-orange disc with a soft rim, an orange disc inside it and a small yellow-white core that
     * is gone by 40 % of the life. It cools to a dull red and fades with the decal's alpha.
     */
    private static void renderHeat(Live l, double age, float alpha) {
        float t = (float) Math.min(1.0, age / l.lifetime);
        float cool = Math.min(1f, t / 0.75f);
        MeshSink base = VfxDrawQueue.sink(VfxTextures.DECAL_HEAT, Style.DECAL);
        MeshSink mid = VfxDrawQueue.sink(VfxTextures.DECAL_HEAT_MID, Style.DECAL);
        float coreA = Math.max(0f, 1f - t / 0.4f);
        MeshSink core = coreA > 0.01f ? VfxDrawQueue.sink(VfxTextures.DECAL_HEAT_CORE, Style.DECAL) : null;
        for (Piece p : l.pieces) {
            for (int i = 0; i < 4; i++) {
                base.vertex(p.corners[i * 3], p.corners[i * 3 + 1], p.corners[i * 3 + 2], p.uvs[i * 2], p.uvs[i * 2 + 1],
                        0.85f - 0.35f * cool, 0.16f - 0.11f * cool, 0.04f, 0.9f * alpha);
                mid.vertex(p.corners[i * 3], p.corners[i * 3 + 1], p.corners[i * 3 + 2], p.uvs[i * 2], p.uvs[i * 2 + 1],
                        1.0f - 0.3f * cool, 0.5f - 0.4f * cool, 0.06f, 0.95f * alpha);
                if (core != null) {
                    core.vertex(p.corners[i * 3], p.corners[i * 3 + 1], p.corners[i * 3 + 2], p.uvs[i * 2], p.uvs[i * 2 + 1],
                            1.0f, 0.9f - 0.3f * t, 0.45f - 0.3f * t, coreA * alpha);
                }
            }
        }
    }

    /** Queues every live decal for this frame (called by {@link VfxFrame}). */
    static void render(float partialTick) {
        if (LIVE.isEmpty()) return;
        if (!VfxConfig.decals()) return;
        VfxTextures.Palette ember = VfxTextures.palette(VfxRamp.FIRE);
        for (Live l : LIVE) {
            double age = l.age + partialTick;
            float alpha = DecalMath.alpha(age, l.lifetime);
            if (alpha <= 0.003f) continue;
            ResourceLocation tex = switch (l.kind) {
                case SCORCH, CRACK -> VfxTextures.DECAL_SCORCH;
                case CHAR -> VfxTextures.DECAL_CHAR;
                case HEAT -> VfxTextures.DECAL_HEAT;
                case FROST -> VfxTextures.DECAL_FROST;
                case WET -> VfxTextures.DECAL_WET;
            };
            // A wet patch darkens the block with a blue-grey, frost is an icy cyan (white vanishes on pale stone).
            if (l.kind == DecalKind.HEAT) {
                renderHeat(l, age, alpha);
                continue;
            }
            float cr = l.kind == DecalKind.WET ? 0.2f : l.kind == DecalKind.FROST ? 0.62f : 1f;
            float cg = l.kind == DecalKind.WET ? 0.3f : l.kind == DecalKind.FROST ? 0.86f : l.kind == DecalKind.CHAR ? 0.8f : 1f;
            float cb = l.kind == DecalKind.WET ? 0.45f : l.kind == DecalKind.CHAR ? 0.6f : 1f;
            MeshSink sink = VfxDrawQueue.sink(tex, Style.DECAL);
            float glow = l.kind == DecalKind.SCORCH ? DecalMath.glow(age)
                    : l.kind == DecalKind.CHAR ? charGlow(age) : 0f;
            MeshSink glowSink = glow > 0.01f ? VfxDrawQueue.sink(
                    l.kind == DecalKind.CHAR ? VfxTextures.DECAL_CHAR_GLOW : VfxTextures.DECAL_SCORCH_GLOW, Style.GLOW) : null;
            float[] hot = l.kind == DecalKind.CHAR ? DULL_EMBER : ember.body();
            for (Piece p : l.pieces) {
                for (int i = 0; i < 4; i++) {
                    sink.vertex(p.corners[i * 3], p.corners[i * 3 + 1], p.corners[i * 3 + 2],
                            p.uvs[i * 2], p.uvs[i * 2 + 1], cr, cg, cb, alpha);
                }
                if (glowSink != null) {
                    for (int i = 0; i < 4; i++) {
                        glowSink.vertex(p.corners[i * 3], p.corners[i * 3 + 1], p.corners[i * 3 + 2],
                                p.uvs[i * 2], p.uvs[i * 2 + 1], hot[0], hot[1], hot[2], glow * alpha);
                    }
                }
            }
        }
    }
}
