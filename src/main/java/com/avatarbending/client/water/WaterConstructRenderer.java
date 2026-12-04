package com.avatarbending.client.water;

import com.avatarbending.core.water.HeldMassOrbit;
import com.avatarbending.core.water.BigWaterRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterTorrentRules;
import com.avatarbending.entity.water.IceGauntletConstruct;
import com.avatarbending.entity.water.IceSledConstruct;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.core.water.WaterCloakRules;
import com.avatarbending.entity.water.WaterCloakConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterSnareConstruct;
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
import net.minecraft.world.entity.player.Player;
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

    private static final WaterMeshes.Mesh SLED_BOARD = WaterMeshes.board();
    private static final WaterMeshes.Mesh SLED_CREST = WaterMeshes.merge(java.util.List.of(
            WaterMeshes.crystal(11, 5, 1.0f, 0.2f, 0.22f, 0.22f),
            WaterMeshes.rotated(WaterMeshes.crystal(12, 4, 0.7f, 0.1f, 0.16f, 0.16f), 0.55, 0.35, 0.1f),
            WaterMeshes.rotated(WaterMeshes.crystal(13, 4, 0.7f, 0.1f, 0.16f, 0.16f), -0.55, 0.35, 0.1f)));

    /** A long slender spike, +X tip: {@code front}/{@code back} are the tip distances the crystal was built with. */
    private record Spike(WaterMeshes.Mesh mesh, float front, float back) {}

    /** The links of the ice whip's frozen end: slender pointed crystals, front and back tips one unit out. */
    private static final WaterMeshes.Mesh[] WHIP_LINKS = {
            WaterMeshes.crystal(31, 6, 1.0f, 1.0f, 0.42f, 0.42f), WaterMeshes.crystal(32, 5, 1.0f, 1.0f, 0.36f, 0.36f)};

    /** The ice whip's cuff (a chunky faceted body, unit radius) and the claws curled back round the target. */
    private static final WaterMeshes.Mesh WHIP_CUFF = WaterMeshes.chunk(41, 8);
    private static final WaterMeshes.Mesh WHIP_CLAW = WaterMeshes.crystal(43, 5, 1.6f, 0.3f, 0.34f, 0.34f);
    /** A mist-step pillar: a hexagonal column with a pointed crown, and a chunky base. */
    private static final WaterMeshes.Mesh PILLAR_COLUMN = WaterMeshes.crystal(51, 6, 1.0f, 0.7f, 0.5f, 0.5f);
    private static final WaterMeshes.Mesh PILLAR_BASE = WaterMeshes.chunk(53, 7);

    private static final Spike CLOAK_SPIKE = new Spike(WaterMeshes.crystal(21, 6, 1.5f, 0.25f, 0.16f, 0.16f), 1.5f, 0.25f);

    /** A round, bevelled ice disc (+X is its face normal). */
    private static final WaterMeshes.Mesh DISC = WaterMeshes.disc(14, 0.1f, 0.78f);

    /** One ice talon of the claws, +X tip. */
    private static final WaterMeshes.Mesh TALON = WaterMeshes.crystal(51, 5, 1.0f, 0.12f, 0.1f, 0.1f);
    /** The gauntlet: a faceted fist of ice, the forearm sleeve behind it, and a knuckle spike. */
    private static final WaterMeshes.Mesh FIST = WaterMeshes.chunk(7, 7);

    public WaterConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        // The held mass is drawn at the holder's hand, which can sit just outside its own box.
        // Also the big ones: a tall spout, a wide maelstrom and the rain field reach far outside their small box.
        return entity instanceof WaterMassConstruct || entity instanceof WaterSpoutConstruct
                || entity instanceof SuspendedRainConstruct || entity instanceof WaterCloakConstruct
                || entity instanceof IceGauntletConstruct || entity instanceof IceSledConstruct || entity instanceof WaterSnareConstruct
                || entity instanceof com.avatarbending.entity.water.SpiritTendrilConstruct
                || entity instanceof com.avatarbending.entity.water.IceWhipConstruct
                || (entity instanceof WaterProjectileConstruct shot && (shot.syncedKind() == Kind.BLAST || shot.syncedKind() == Kind.GROUND_WAVE || shot.syncedKind() == Kind.CRESCENT))
                || (entity instanceof WaterWardConstruct curtain && (curtain.kind() == WaterWardConstruct.Kind.CURTAIN || curtain.kind() == WaterWardConstruct.Kind.CRASH
                        || (curtain.kind() == WaterWardConstruct.Kind.DISC && curtain.phase() == WaterPhase.LIQUID)))
                || super.shouldRender(entity, frustum, x, y, z);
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
            } else if (entity instanceof WaterSnareConstruct snare) {
                double[] n = com.avatarbending.core.water.WaterSnareRules.normalAt(snare.tickCount + partialTicks);
                WaterBodyRenderer.snareRing(pose, buffers, light, (float) snare.radiusNow(partialTicks),
                        new Vec3(n[0], n[1], n[2]), time, cam);
            } else if (entity instanceof com.avatarbending.entity.water.SpiritTendrilConstruct tendril) {
                WaterBodyRenderer.spiritTendril(pose, buffers, light, tendril.toTarget(), tendril.tickCount + partialTicks,
                        time, cam, tendril.getId());
            } else if (entity instanceof WaterSpoutConstruct spout) {
                switch (spout.kind()) {
                    case SPOUT -> WaterBodyRenderer.column(pose, buffers, light, spout.columnHeight(), time, cam, spout.getId());
                    case MAELSTROM -> WaterBodyRenderer.funnel(pose, buffers, light, (float) spout.maelstromRadius(),
                            time, cam, spout.getId());
                    case TORNADO -> WaterBodyRenderer.tornado(pose, buffers, light, time, cam, spout.getId());
                    case DRILL -> {
                        float t = spout.tickCount + partialTicks;
                        float grow = Math.min(t / 4f, (WaterSpoutConstruct.DRILL_TICKS - t) / 3f); // extends, holds, withdraws
                        WaterBodyRenderer.drill(pose, buffers, light, spout.getViewVector(partialTicks), spout.columnHeight(),
                                grow, time, cam, spout.getId());
                    }
                }
            } else if (entity instanceof WaterWardConstruct ward) {
                if (ward.kind() == WaterWardConstruct.Kind.RINGS) renderRings(ward, time, cam, pose, buffers, light);
                else if (ward.kind() == WaterWardConstruct.Kind.CURTAIN) renderCurtain(ward, partialTicks, time, cam, pose, buffers, light);
                else if (ward.kind() == WaterWardConstruct.Kind.CRASH) renderCrash(ward, partialTicks, time, cam, pose, buffers);
                else if (ward.kind() == WaterWardConstruct.Kind.DISC && phase == WaterPhase.LIQUID) {
                    WaterBodyRenderer.shieldDisc(pose, buffers, light, ward.getViewVector(partialTicks), (float) ward.radius(), time, cam, ward.getId());
                }
            } else if (entity instanceof com.avatarbending.entity.water.IceWhipConstruct whip) {
                renderIceWhip(whip, partialTicks, cam, pose, buffers, light);
            } else if (entity instanceof SuspendedRainConstruct) {
                WaterBodyRenderer.droplets(pose, buffers, light, (float) SuspendedRainConstruct.RADIUS, -2.2f, 5.5f, 300,
                        entity.tickCount + partialTicks, SuspendedRainConstruct.SETTLE_TICKS, time, cam, entity.getId());
            } else if (entity instanceof IceSledConstruct sled) {
                // The sled is the big one (size 0.8, synced before the entity joins); a mist-step pillar is size 0.5.
                if (sled.size() > 0.7f) renderSled(sled, partialTicks, cam, pose, buffers, light);
                else renderPillar(sled, partialTicks, cam, pose, buffers, light);
            } else if (entity instanceof IceGauntletConstruct hands) {
                renderIceHands(hands, partialTicks, origin, cam, pose, buffers, light);
            } else if (entity instanceof WaterCloakConstruct cloak) {
                renderCloakSpikes(cloak, partialTicks, cam, pose, buffers, light);
                if (phase != WaterPhase.ICE) renderCloakArms(cloak, time, cam, pose, buffers, light);
            } else if (phase == WaterPhase.ICE && entity.rendersAsBlock()) {
                float r = (float) HeldMassOrbit.bodyRadius(entity.size());
                WaterBodyRenderer.ice(pose, buffers, light, new Vec3(0, entity.size() * 0.5, 0),
                        WaterMeshes.chunk(entity.getId(), 6), r * 1.1f, new Vec3(1, 0, 0), 0f, cam);
            }
        }
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    /**
     * A mist-step pillar: a chunky pale-cyan ice column rising out of the water under a footfall in a few ticks (an
     * ice stub in the floor cell, the crown 0.8 above it), then sinking back before it melts.
     */
    private void renderPillar(IceSledConstruct pillar, float partial, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                              int light) {
        float rise = (float) com.avatarbending.core.water.IceSledRules.pillarRise(pillar.tickCount + partial);
        if (rise <= 0.01f) return;
        float h = 0.95f * rise;
        WaterBodyRenderer.iceBright(pose, buffers, light, new Vec3(0, h * 0.3, 0), PILLAR_BASE, 0.62f * (0.4f + 0.6f * rise),
                new Vec3(1, 0, 0), 0.3f, cam, 1.05f);
        WaterBodyRenderer.iceBright(pose, buffers, light, new Vec3(0, h * 0.5, 0), PILLAR_COLUMN, 0.62f * rise,
                new Vec3(0, 1, 0), 0f, cam, 1.2f);
        WaterBodyRenderer.ice(pose, buffers, light, new Vec3(0.3, h * 0.25, 0.15), PILLAR_COLUMN, 0.34f * rise,
                new Vec3(0.35, 1, 0.1), 1.2f, cam);
        WaterBodyRenderer.ice(pose, buffers, light, new Vec3(-0.28, h * 0.2, -0.2), PILLAR_COLUMN, 0.3f * rise,
                new Vec3(-0.3, 1, 0.25), 2.1f, cam);
    }

    /**
     * The ice sled: a pale-blue translucent board lying flat under the rider's feet, along the sled's heading,
     * with a bow crest of three crystals at the nose.
     */
    private void renderSled(IceSledConstruct sled, float partial, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                            int light) {
        Vec3 heading = Vec3.directionFromRotation(0, sled.getViewYRot(partial));
        float rock = (float) Math.sin((sled.tickCount + partial) * 0.5) * 0.012f;
        Vec3 centre = new Vec3(0, 0.12 + rock, 0);
        WaterBodyRenderer.ice(pose, buffers, light, centre, SLED_BOARD, 1.0f, heading, 0f, cam);
        WaterBodyRenderer.ice(pose, buffers, light, centre.add(heading.scale(1.2)).add(0, 0.2, 0), SLED_CREST, 0.55f,
                heading, 0f, cam);
    }

    /**
     * Ice on the bender's hands, from the interpolated body so it never lags the hand: the claws are three curved
     * talons standing off each fist (they grow in over the first ticks); the gauntlet is a faceted ice fist about a
     * third bigger than the hand, with a forearm sleeve and a spike on the knuckles.
     */
    private void renderIceHands(IceGauntletConstruct g, float partial, Vec3 origin, Vec3 cam, PoseStack pose,
                                MultiBufferSource buffers, int light) {
        if (!(g.level().getEntity(g.ownerEntityId()) instanceof Player owner)) return;
        Vec3 feet = owner.getPosition(partial).subtract(origin);
        Vec3 f = Vec3.directionFromRotation(0, owner.getViewYRot(partial));
        Vec3 r = new Vec3(-f.z, 0, f.x);
        float time = g.tickCount + partial;
        if (g.isClaws()) {
            float grow = Math.min(1f, time / 5f) * Math.min(1f, (IceGauntletConstruct.CLAWS_TICKS - time) / 4f);
            if (grow <= 0f) return;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 hand = feet.add(0, 1.12, 0).add(f.scale(0.58)).add(r.scale(0.3 * side));
                for (int k = -1; k <= 1; k++) {
                    Vec3 dir = f.yRot((float) (k * 0.2)).add(r.scale(0.06 * side * k)).add(0, -0.22 + 0.07 * k, 0).normalize();
                    float s = 0.95f * grow;
                    WaterBodyRenderer.ice(pose, buffers, light, hand.add(dir.scale(0.12 * s + 0.04)), TALON, s, dir, 0f, cam);
                }
                WaterBodyRenderer.ice(pose, buffers, light, hand, FIST, 0.1f * grow + 0.04f, f, time * 0.05f, cam);
            }
            return;
        }
        // The sheath of the gauntlet is drawn on the arm itself by IceGauntletLayer.
    }

    /**
     * The ice whip's frozen end: a chain of overlapping faceted crystals along the segment the server syncs, each
     * turned a little from the last, so it reads as a solid icicle rope gripping the target.
     */
    private void renderIceWhip(com.avatarbending.entity.water.IceWhipConstruct whip, float partial, Vec3 cam,
                               PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 seg = whip.segment();
        double len = seg.length();
        if (len < 0.2) return;
        float age = whip.tickCount + partial;
        float grow = (float) com.avatarbending.core.water.WaterWhipRules.freezeGrow(age);
        float flash = (float) com.avatarbending.core.water.WaterWhipRules.frostFlash(age);
        Vec3 dir = seg.scale(1.0 / len);
        Vec3[] fr = WaterBodyRenderer.frame(dir);
        // The thick frozen rope: overlapping crystals about 0.3 across along the last stretch before the target.
        double rope = Math.min(len, com.avatarbending.core.water.WaterWhipRules.FROZEN_ROPE_LENGTH + 0.6);
        double from = len - rope;
        int links = Math.max(2, (int) Math.ceil(len / 0.45));
        double step = len / links;
        for (int k = 0; k < links; k++) {
            double at = step * (k + 0.5);
            boolean thick = at >= from;
            float scale = (thick ? 0.40f : 0.30f) * (0.4f + 0.6f * grow);
            WaterBodyRenderer.ice(pose, buffers, light, dir.scale(at), WHIP_LINKS[k % 2], scale, dir, 0.9f * k, cam);
        }
        // The cuff: a chunky faceted body about a block across at the target, a ring of claws curling back round it.
        Vec3 end = seg;
        float c = 0.5f * grow;
        WaterBodyRenderer.ice(pose, buffers, light, end, WHIP_CUFF, c, dir, 0.4f, cam);
        WaterBodyRenderer.iceBright(pose, buffers, light, end.subtract(dir.scale(0.25 * grow)), WHIP_CUFF, 0.32f * grow,
                dir, 1.7f, cam, 1.15f);
        int claws = 6;
        for (int i = 0; i < claws; i++) {
            double a = i * Math.PI * 2 / claws + 0.3;
            Vec3 radial = fr[1].scale(Math.cos(a)).add(fr[2].scale(Math.sin(a)));
            Vec3 root = end.add(radial.scale(0.42 * grow)).subtract(dir.scale(0.1));
            Vec3 claw = dir.scale(-0.8).subtract(radial.scale(0.25)).normalize();
            WaterBodyRenderer.ice(pose, buffers, light, root.add(claw.scale(0.3 * grow)), WHIP_CLAW, 0.34f * grow,
                    claw, 0.5f * i, cam);
        }
        if (flash > 0.01f) {
            // The frost flash as the rope freezes: a bright burst of ice at the cuff that fades in a few ticks.
            WaterBodyRenderer.iceBright(pose, buffers, light, end, WHIP_CUFF, (0.5f + 0.5f * (1 - flash)) * 0.9f, dir,
                    0.9f, cam, 1f + 1.2f * flash);
        }
    }

    /** The liquid tendrils of a water cloak: round opaque tubes, curled at the tip (geometry from the pure rules). */
    private void renderCloakArms(WaterCloakConstruct cloak, float time, Vec3 cam, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        float[] a = cloak.arms();
        if (a.length < 8) return;
        double fx = a[0], fz = a[1];
        double rx = -fz, rz = fx;
        for (int i = 0; i < (a.length - 5) / 3; i++) {
            WaterCloakRules.Point tip = new WaterCloakRules.Point(a[5 + 3 * i], a[6 + 3 * i], a[7 + 3 * i]);
            WaterCloakRules.Path path = WaterCloakRules.tendrilPath(i, tip, true);
            double[][] c = new double[path.points().size()][3];
            for (int k = 0; k < c.length; k++) {
                WaterCloakRules.Point p = path.points().get(k);
                c[k][0] = a[2] + rx * p.right() + fx * p.forward();
                c[k][1] = a[3] + p.up();
                c[k][2] = a[4] + rz * p.right() + fz * p.forward();
            }
            WaterBodyRenderer.tendril(pose, buffers, light, c, path.radii(), time, cam);
        }
    }

    /**
     * The frozen tendril tips of a water cloak: one long pointed ice spike at each tip (the server syncs where the
     * tips are and which way they point), so a tendril frozen mid-swing reads as an ice spear.
     */
    private void renderCloakSpikes(WaterCloakConstruct cloak, float partial, Vec3 cam, PoseStack pose,
                                   MultiBufferSource buffers, int light) {
        float[] s = cloak.spikes();
        if (s.length == 0 || cloak.phase() != WaterPhase.ICE) return;
        for (int i = 0; i + 7 <= s.length; i += 7) {
            Vec3 base = new Vec3(s[i], s[i + 1], s[i + 2]);
            Vec3 dir = new Vec3(s[i + 3], s[i + 4], s[i + 5]);
            float length = s[i + 6];
            if (dir.lengthSqr() < 1e-6) continue;
            float scale = length / (CLOAK_SPIKE.front() + CLOAK_SPIKE.back());
            Vec3 centre = base.add(dir.normalize().scale(CLOAK_SPIKE.back() * scale));
            WaterBodyRenderer.ice(pose, buffers, light, centre, CLOAK_SPIKE.mesh(), scale, dir, 0.3f * i, cam);
        }
    }

    /** One to three rings at waist, chest and overhead (heights relative to the ward, which rides the bender's hips + 1.1). */
    private void renderRings(WaterWardConstruct ward, float time, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                             int light) {
        double[] heights = com.avatarbending.ability.water.WaterWardVfx.RING_HEIGHTS;
        for (int i = 0; i < Math.max(1, Math.min(3, ward.rings())); i++) {
            float r = (float) com.avatarbending.ability.water.WaterWardVfx.ringRadius(i, ward.radius(), ward.isRazor());
            float tiltX = 0.10f * (float) Math.sin(time * 0.09 + i * 2.1);
            float tiltZ = 0.10f * (float) Math.cos(time * 0.11 + i * 1.3);
            double head = time * (i % 2 == 0 ? 0.16 : -0.19) + i * 2.0;
            WaterBodyRenderer.ring(pose, buffers, light, new Vec3(0, heights[i] - 1.1, 0), r, tiltX, tiltZ, head,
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
            WaterBodyRenderer.ice(pose, buffers, light, centre, WaterMeshes.chunk(mass.getId(), 6), r * 1.2f,
                    new Vec3(Math.cos(time * 0.02), 0, Math.sin(time * 0.02)), time * 0.015f, cam);
        } else {
            int tint = mass.tint();
            WaterBodyRenderer.liquidTint = tint < 0 ? null
                    : new float[]{((tint >> 16) & 255) / 255f, ((tint >> 8) & 255) / 255f, (tint & 255) / 255f};
            try {
                WaterBodyRenderer.liquid(pose, buffers, light, centre, r, heading, HELD, time, cam, mass.getId());
            } finally {
                WaterBodyRenderer.liquidTint = null;
            }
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
        if (kind == Kind.CRESCENT) {
            if (heading.lengthSqr() > 1e-6) WaterBodyRenderer.crescent(pose, buffers, light, heading, cam);
            return;
        }
        if (kind == Kind.SNOWBALL) {
            WaterBodyRenderer.snow(pose, buffers, light, c, 0.7f * size, seed); // a fist-sized clump, readable at range
            return;
        }
        if (phase == WaterPhase.ICE) {
            float s = (kind == Kind.ICE_SHARD || kind == Kind.ICE_DART ? 0.667f : 0.6f) * size;
            WaterMeshes.Mesh mesh = switch (kind) {
                // A dagger, tapered at both ends: about 0.35 block long at the dart size (1.95 units x 0.18).
                case ICE_DART, ICE_SHARD -> WaterMeshes.crystal(seed, 4, 1.15f, 0.85f, 0.75f, 0.5f);
                case ICE_SPEAR -> WaterMeshes.crystal(seed, 6, 2.6f, 2.0f, 0.26f, 0.26f);
                case ICE_DISC -> DISC; // a flat disc, built round the +X axis so a vertical heading lays it flat
                case BLAST -> WaterMeshes.merge(java.util.List.of(
                        WaterMeshes.crystal(seed, 6, 1.2f, 1.0f, 0.9f, 0.6f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 1, 5, 0.9f, 0.3f, 0.3f, 0.3f), 0.8, 0.3, 0.2f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 2, 5, 0.9f, 0.3f, 0.3f, 0.3f), -0.9, -0.2, 0.2f)));
                default -> WaterMeshes.merge(java.util.List.of( // a jagged slug / frozen bullet
                        WaterMeshes.crystal(seed, 6, 1.5f, 1.2f, 0.7f, 0.62f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 1, 4, 0.7f, 0.2f, 0.18f, 0.18f), 2.4, 0.5, 0.25f),
                        WaterMeshes.rotated(WaterMeshes.crystal(seed + 2, 4, 0.6f, 0.2f, 0.16f, 0.16f), -2.5, -0.4, 0.25f)));
            };
            if (kind == Kind.ICE_DISC) {
                // A round disc about 0.85 block across, its face turned toward the camera and wobbling (a thrown
                // plate precessing), so the round face shows most of the time and flashes thin as it tips; the
                // facets spin. Each disc out of step with the others.
                Vec3 toCam = cam.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : cam.normalize();
                Vec3[] fr = WaterBodyRenderer.frame(toCam);
                double phi = time * 0.5 + seed * 1.3;
                double tilt = 0.75 + 0.35 * Math.sin(time * 0.31 + seed);
                Vec3 side = fr[1].scale(Math.cos(phi)).add(fr[2].scale(Math.sin(phi)));
                Vec3 normal = toCam.scale(Math.cos(tilt)).add(side.scale(Math.sin(tilt)));
                WaterBodyRenderer.ice(pose, buffers, light, c, mesh, 1.25f * size, normal, time * 0.9f + seed * 0.7f, cam);
                return;
            }
            if (kind == Kind.ICE_DART || kind == Kind.ICE_SHARD) {
                // Translucent steel-blue (#7e93ab) at alpha 0.6 with a white glint; pointing along the aim (the
                // entity's rotation) so the hanging cloud reads as a swarm of daggers aimed at the target.
                Vec3 aimDir = Vec3.directionFromRotation(-shot.getXRot(), shot.getYRot());
                WaterBodyRenderer.iceTinted(pose, buffers, light, c, mesh, s, aimDir, time * 0.07f + seed * 0.9f, cam, DAGGER_RGB, 0.72f);
                return;
            }
            float spin = time * 0.12f;
            WaterBodyRenderer.ice(pose, buffers, light, c, mesh, s, heading, spin, cam);
            return;
        }
        if (kind == Kind.GROUND_WAVE) {
            renderGroundWave(shot, partial, time, cam, pose, buffers, light);
            return;
        }
        boolean blast = kind == Kind.BLAST;
        if (blast) {
            // The charged shot is a connected torrent from the hands (where it left) to its head.
            // The column runs from where the shot left the hands to its head.
            int landed = shot.lingerLeft();
            Vec3 tail = shot.launchOrigin().subtract(shot.getPosition(partial));
            if (tail.length() < 0.4) return;
            // Draining: over the last 5 ticks the hand end pulls in toward the target.
            float drain = landed < 0 ? 0f : Math.max(0f, Math.min(1f, (5f - (landed - partial)) / 5f));
            WaterBodyRenderer.torrent(pose, buffers, light, tail, WaterTorrentRules.width(size), time, cam, seed, drain);
            return;
        }
        WaterBodyRenderer.liquid(pose, buffers, light, c, (blast ? 0.36f : 0.42f) * size, heading,
                blast ? BLAST : BULLET, time, cam, seed);
    }

    /** The big-source ground wave: the floor under each lateral sample is read from the world so the front hugs the stairs. */
    private void renderGroundWave(WaterProjectileConstruct shot, float partial, float time, Vec3 cam, PoseStack pose,
                                  MultiBufferSource buffers, int light) {
        Vec3 heading = new Vec3(shot.getX() - shot.xo, 0, shot.getZ() - shot.zo);
        if (heading.lengthSqr() < 1e-6) heading = new Vec3(shot.getDeltaMovement().x, 0, shot.getDeltaMovement().z);
        if (heading.lengthSqr() < 1e-6) heading = new Vec3(0, 0, 1);
        heading = heading.normalize();
        float width = BigWaterRules.waveWidth(shot.size());
        float height = BigWaterRules.waveHeight(shot.size());
        Vec3 side = new Vec3(-heading.z, 0, heading.x);
        Vec3 at = shot.getPosition(partial);
        int n = 17;
        double[] lift = new double[n];
        for (int i = 0; i < n; i++) {
            double u = ((double) i / (n - 1) - 0.5) * width;
            double floor = WaterProjectileConstruct.floorAt(shot.level(), at.x + side.x * u, at.y + 0.3, at.z + side.z * u);
            lift[i] = Double.isFinite(floor) ? Math.max(-0.9, Math.min(1.2, floor - at.y)) : 0.0;
        }
        // The wave rides the floor, its base inside the top block: light it from the air above, not from the block.
        int lit = net.minecraft.client.renderer.LevelRenderer.getLightColor(shot.level(),
                net.minecraft.core.BlockPos.containing(at.x, at.y + 0.8, at.z));
        WaterBodyRenderer.groundWave(pose, buffers, lit, heading, width, height, lift, time, cam, shot.getId());
    }

    /** The crash wave (round-2 item 09): a tube ring that hugs the floor out to where each sector broke. */
    private void renderCrash(WaterWardConstruct wave, float partial, float time, Vec3 cam, PoseStack pose,
                             MultiBufferSource buffers) {
        int ticks = wave.crashTicks();
        if (ticks < 0) return;
        float t = ticks + partial;
        var front = wave.crashFront(partial);
        double rNow = com.avatarbending.core.water.CrashWaveRules.radius(t);
        int n = com.avatarbending.core.water.CrashWaveRules.SECTORS;
        double[] radii = new double[n], lift = new double[n];
        Vec3 at = wave.getPosition(partial);
        for (int k = 0; k < n; k++) {
            radii[k] = Math.min(rNow, front.broken(k) ? front.radius(k) : rNow);
            double a = com.avatarbending.core.water.CrashWaveRules.angleOf(k);
            double floor = WaterProjectileConstruct.floorAt(wave.level(), at.x + Math.cos(a) * radii[k], front.floor(k) + 0.3,
                    at.z + Math.sin(a) * radii[k]);
            lift[k] = Math.max(-1.0, Math.min(1.2, (Double.isFinite(floor) ? floor : front.floor(k)) - at.y));
        }
        int lit = net.minecraft.client.renderer.LevelRenderer.getLightColor(wave.level(),
                net.minecraft.core.BlockPos.containing(at.x, at.y + 0.8, at.z));
        WaterBodyRenderer.crashRing(pose, buffers, lit, radii, lift,
                (float) com.avatarbending.core.water.CrashWaveRules.height(t),
                com.avatarbending.core.water.CrashWaveRules.fade(t), time, cam, wave.getId());
    }

    /** The water curtain: rises out of the ground, stands, leans and falls; fades as the fallen water spreads. */
    private void renderCurtain(WaterWardConstruct wall, float partial, float time, Vec3 cam, PoseStack pose,
                               MultiBufferSource buffers, int light) {
        int topple = wall.toppleTicks();
        float rise = BigWaterRules.rise(wall.tickCount + partial);
        float lean = topple < 0 ? 0f : BigWaterRules.lean(topple + partial);
        float fade = topple < BigWaterRules.TOPPLE_TICKS ? 0f
                : Math.min(1f, (topple + partial - BigWaterRules.TOPPLE_TICKS) / BigWaterRules.SPREAD_TICKS);
        WaterBodyRenderer.curtain(pose, buffers, light, wall.facing(), BigWaterRules.CURTAIN_WIDTH,
                BigWaterRules.CURTAIN_HEIGHT * rise, lean, fade, time, cam, wall.getId());
    }

    /** Steel blue #7e93ab, lifted a little for the facet shading. */
    private static final float[] DAGGER_RGB = {0.36f, 0.62f, 1.0f};

    @Override
    public ResourceLocation getTextureLocation(T entity) { return InventoryMenu.BLOCK_ATLAS; }
}
