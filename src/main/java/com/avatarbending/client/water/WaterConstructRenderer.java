package com.avatarbending.client.water;

import com.avatarbending.core.water.HeldMassOrbit;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct.Kind;
import com.avatarbending.entity.water.WaterSpoutConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/**
 * Draws water constructs as real bodies of water and ice ({@link WaterBodyRenderer} on
 * {@link WaterMeshes}); the server's droplet / frost particles stay on top of them.
 *
 * <ul>
 *   <li><b>Held mass</b> ({@link WaterMassConstruct}): a wobbling, glossy globe of water hanging
 *       beside the holder's lead hand - placed from the holder's INTERPOLATED position and yaw with
 *       the same {@link HeldMassOrbit} maths the server uses, so it stays on the hand between
 *       updates. Frozen: a faceted ice chunk of the same size. Vapor: particles only.</li>
 *   <li><b>Projectile</b> ({@link WaterProjectileConstruct}): shaped per synced kind and stretched
 *       along its motion - a bullet is a teardrop slug of water, a blast a broad, wavy body; ice
 *       kinds are crystals (slug: a jagged shard, dart: thin, spear: long, disc: flat and spinning);
 *       a snowball is a packed snow clump.</li>
 *   <li><b>Spout</b> ({@link WaterSpoutConstruct}): a twisting, fluted, translucent column of water
 *       with two strands wound up it round the bender's legs ({@link WaterBodyRenderer#column}); the
 *       maelstrom is a whirlpool funnel with crests of foam ({@link WaterBodyRenderer#funnel}).</li>
 *   <li><b>Rings</b> ({@link WaterWardConstruct} of kind RINGS): one to three closed tubes of
 *       water at waist, chest and overhead, each with a head of water circling it; razor rings are
 *       thin toothed ice blades.</li>
 *   <li><b>Suspended rain</b> ({@link SuspendedRainConstruct}): a field of hanging droplets that
 *       finish falling and then glint where they hang.</li>
 *   <li>Any other water construct in ICE (with {@code rendersAsBlock}) is a faceted ice chunk sized
 *       by {@code size()}; liquid / vapor ones stay particles (their own renderers may add more).</li>
 * </ul>
 */
public class WaterConstructRenderer<T extends WaterConstruct> extends EntityRenderer<T> {
    private static final WaterBodyRenderer.Shape HELD =
            new WaterBodyRenderer.Shape(1.05f, 1.1f, 1f, 0.94f, 0.05f, 0.09f, 0.16f, 0.015f);
    private static final WaterBodyRenderer.Shape BULLET =
            new WaterBodyRenderer.Shape(1.0f, 2.3f, 0.82f, 0.82f, 0.5f, 0.08f, 0.45f, 0.04f);
    private static final WaterBodyRenderer.Shape BLAST =
            new WaterBodyRenderer.Shape(0.95f, 1.7f, 1.6f, 0.9f, 0.35f, 0.16f, 0.4f, 0.07f);

    public WaterConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        // The held mass is drawn at the holder's hand, which can sit just outside its own box.
        // Also the big ones: a tall spout, a wide maelstrom and the rain field reach far outside their small box.
        return entity instanceof WaterMassConstruct || entity instanceof WaterSpoutConstruct
                || entity instanceof SuspendedRainConstruct || super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        WaterPhase phase = entity.phase();
        if (phase != WaterPhase.VAPOR) {
            Vec3 origin = entity.getPosition(partialTicks);
            Vec3 cam = this.entityRenderDispatcher.camera.getPosition().subtract(origin);
            float time = entity.tickCount + partialTicks;
            if (entity instanceof WaterMassConstruct mass) {
                renderHeld(mass, phase, partialTicks, time, origin, cam, pose, buffers, light);
            } else if (entity instanceof WaterProjectileConstruct shot) {
                renderShot(shot, phase, partialTicks, time, cam, pose, buffers, light);
            } else if (entity instanceof WaterSpoutConstruct spout) {
                switch (spout.kind()) {
                    case SPOUT -> WaterBodyRenderer.column(pose, buffers, light, spout.columnHeight(), time, cam, spout.getId());
                    case MAELSTROM -> WaterBodyRenderer.funnel(pose, buffers, light, (float) spout.maelstromRadius(),
                            time, cam, spout.getId());
                    case DRILL -> {
                        float t = spout.tickCount + partialTicks;
                        float grow = Math.min(t / 4f, (WaterSpoutConstruct.DRILL_TICKS - t) / 3f); // extends, holds, withdraws
                        WaterBodyRenderer.drill(pose, buffers, light, spout.getViewVector(partialTicks), spout.columnHeight(),
                                grow, time, cam, spout.getId());
                    }
                }
            } else if (entity instanceof WaterWardConstruct ward) {
                if (ward.kind() == WaterWardConstruct.Kind.RINGS) renderRings(ward, time, cam, pose, buffers, light);
            } else if (entity instanceof SuspendedRainConstruct) {
                WaterBodyRenderer.droplets(pose, buffers, light, (float) SuspendedRainConstruct.RADIUS, -2.2f, 5.5f, 360,
                        entity.tickCount + partialTicks, SuspendedRainConstruct.SETTLE_TICKS, time, cam, entity.getId());
            } else if (phase == WaterPhase.ICE && entity.rendersAsBlock()) {
                float r = (float) HeldMassOrbit.bodyRadius(entity.size());
                WaterBodyRenderer.ice(pose, buffers, light, new Vec3(0, entity.size() * 0.5, 0),
                        WaterMeshes.chunk(entity.getId(), 3), r * 1.1f, new Vec3(1, 0, 0), 0f, cam);
            }
        }
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    /** One to three rings at waist, chest and overhead (heights relative to the ward, which rides the bender's hips + 1.1). */
    private void renderRings(WaterWardConstruct ward, float time, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                             int light) {
        double[] heights = {-0.4, 0.25, 0.95};
        float r = (float) ward.radius();
        for (int i = 0; i < Math.max(1, Math.min(3, ward.rings())); i++) {
            float tiltX = 0.10f * (float) Math.sin(time * 0.09 + i * 2.1);
            float tiltZ = 0.10f * (float) Math.cos(time * 0.11 + i * 1.3);
            double head = time * (i % 2 == 0 ? 0.16 : -0.19) + i * 2.0;
            WaterBodyRenderer.ring(pose, buffers, light, new Vec3(0, heights[i], 0), r, tiltX, tiltZ, head,
                    ward.isRazor(), time, cam);
        }
    }

    private void renderHeld(WaterMassConstruct mass, WaterPhase phase, float partial, float time, Vec3 origin,
                            Vec3 cam, PoseStack pose, MultiBufferSource buffers, int light) {
        float size = mass.size();
        float r = (float) HeldMassOrbit.bodyRadius(size);
        Vec3 centre = new Vec3(0, size * 0.5, 0);
        Vec3 heading = new Vec3(1, 0, 0);
        Entity holder = mass.holderId() >= 0 ? mass.level().getEntity(mass.holderId()) : null;
        if (holder instanceof LivingEntity living) {
            Vec3 feet = living.getPosition(partial);
            float yaw = living.getViewYRot(partial);
            Vec3 at = WaterMassConstruct.hoverPosition(living, feet, yaw, time, size);
            Vec3 next = WaterMassConstruct.hoverPosition(living, feet, yaw, time + 1f, size);
            centre = at.subtract(origin).add(0, size * 0.5, 0);
            heading = next.subtract(at);
        }
        if (phase == WaterPhase.ICE) {
            WaterBodyRenderer.ice(pose, buffers, light, centre, WaterMeshes.chunk(mass.getId(), 3), r * 1.15f,
                    new Vec3(Math.cos(time * 0.02), 0, Math.sin(time * 0.02)), time * 0.015f, cam);
        } else {
            WaterBodyRenderer.liquid(pose, buffers, light, centre, r, heading, HELD, time, cam, mass.getId());
        }
    }

    private void renderShot(WaterProjectileConstruct shot, WaterPhase phase, float partial, float time, Vec3 cam,
                            PoseStack pose, MultiBufferSource buffers, int light) {
        Kind kind = shot.syncedKind();
        if (kind == null) return;
        float size = shot.size();
        Vec3 heading = new Vec3(shot.getX() - shot.xo, shot.getY() - shot.yo, shot.getZ() - shot.zo);
        if (heading.lengthSqr() < 1e-6) heading = shot.getDeltaMovement();
        long seed = shot.getId();
        Vec3 c = Vec3.ZERO;
        if (kind == Kind.SNOWBALL) {
            WaterBodyRenderer.snow(pose, buffers, light, c, 0.35f * size, seed);
            return;
        }
        if (phase == WaterPhase.ICE) {
            float s = 0.42f * size;
            WaterMeshes.Mesh mesh = switch (kind) {
                case ICE_DART -> WaterMeshes.crystal(seed, 4, 1.6f, 0.9f, 0.16f, 0.16f);
                case ICE_SPEAR -> WaterMeshes.crystal(seed, 6, 2.6f, 2.0f, 0.26f, 0.26f);
                case ICE_DISC -> WaterMeshes.crystal(seed, 8, 0.9f, 0.9f, 1.1f, 0.2f);
                case BLAST -> WaterMeshes.merge(java.util.List.of(
                        WaterMeshes.crystal(seed, 6, 1.2f, 1.0f, 0.9f, 0.6f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 1, 5, 0.9f, 0.3f, 0.3f, 0.3f), 0.8, 0.3, 0.2f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 2, 5, 0.9f, 0.3f, 0.3f, 0.3f), -0.9, -0.2, 0.2f)));
                default -> WaterMeshes.merge(java.util.List.of( // a jagged slug / frozen bullet
                        WaterMeshes.crystal(seed, 6, 1.5f, 1.2f, 0.7f, 0.62f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 1, 4, 0.7f, 0.2f, 0.18f, 0.18f), 2.4, 0.5, 0.25f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 2, 4, 0.6f, 0.2f, 0.16f, 0.16f), -2.5, -0.4, 0.25f)));
            };
            float spin = kind == Kind.ICE_DISC ? time * 0.9f : time * 0.12f;
            WaterBodyRenderer.ice(pose, buffers, light, c, mesh, s, heading, spin, cam);
            return;
        }
        boolean blast = kind == Kind.BLAST;
        WaterBodyRenderer.liquid(pose, buffers, light, c, (blast ? 0.32f : 0.36f) * size, heading,
                blast ? BLAST : BULLET, time, cam, seed);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return InventoryMenu.BLOCK_ATLAS; }
}
