package com.avatarbending.entity.fire;

import com.avatarbending.ability.fire.FireballBarrageCurve;
import com.avatarbending.ability.fire.FireballBarrageCurve.Shape;
import com.avatarbending.ability.fire.FireballBarrageVfx;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The timer of a Fireball Barrage (canon "fireball barrage / cloud of flame darts", Fire spec
 * ability 3; the spec's "rapid alternating jabs"). The cast itself throws jab 0 at once; this
 * invisible construct then throws each later jab on its tick ({@link FireballBarrageCurve#jabTick}),
 * so the volley is spread over a fraction of a second like the jabs of the animation, and each jab
 * is aimed along the caster's look vector AT THAT TICK (the volley follows the aim).
 *
 * <p>It is a {@link BendingConstruct} only for the owner bookkeeping and the construct emitter
 * (the later jabs' muzzle flares are construct-emitter plays, so they are not cast starts, R29).
 * It deals no damage itself; every dart is a {@link FireDartConstruct}. It follows its caster, is
 * not saved (a volley interrupted by an unload simply ends), and removes itself after the last
 * jab, or at once if the caster goes offline, dies or leaves the level.
 */
public class FireballVolleyConstruct extends BendingConstruct {

    @Nullable private Shape shape;
    @Nullable private VfxRamp ramp;
    private boolean blueFire;
    private int nextJab;
    private int elapsed;

    public FireballVolleyConstruct(EntityType<? extends FireballVolleyConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Throws jab 0 of {@code shape} now and, if the volley has later jabs, spawns the construct
     * that throws the rest.
     *
     * @return the darts of jab 0 (the later ones belong to the construct)
     */
    public static List<FireDartConstruct> begin(ServerPlayer owner, ResourceLocation abilityId, Shape shape,
                                                boolean blueFire, VfxRamp ramp) {
        List<FireDartConstruct> first = throwJab(owner, abilityId, shape, blueFire, ramp, 0);
        if (shape.jabs() > 1) {
            BendingConstruct.spawn(owner.serverLevel(), FireEntities.FIRE_VOLLEY.get(), owner, abilityId,
                    owner.position(), FireballBarrageCurve.volleyLifeTicks(shape), v -> {
                        v.shape = shape;
                        v.ramp = ramp;
                        v.blueFire = blueFire;
                        v.nextJab = 1;
                    });
        }
        return first;
    }

    /**
     * One jab: {@link Shape#dartsPerJab()} darts from the caster's eye along their CURRENT look
     * vector, each with its own fan slot and jitter, damage scaled once per dart
     * ({@code FireDamage.scale}). Plays the jab's sound. Returns the darts thrown.
     */
    public static List<FireDartConstruct> throwJab(ServerPlayer owner, ResourceLocation abilityId, Shape shape,
                                                   boolean blueFire, VfxRamp ramp, int jab) {
        ServerLevel level = owner.serverLevel();
        RandomSource random = level.random;
        Vec3 look = owner.getLookAngle();
        double[] lookV = {look.x, look.y, look.z};
        int life = FireballBarrageCurve.dartLifeTicks(shape);
        List<FireDartConstruct> thrown = new ArrayList<>(shape.dartsPerJab());
        for (int k = 0; k < shape.dartsPerJab(); k++) {
            double[] d = FireballBarrageCurve.dartDirection(shape, lookV, jab, k,
                    random.nextDouble() * 2.0 - 1.0, random.nextDouble() * 2.0 - 1.0);
            var params = new FireProjectileConstruct.Params(
                    new Vec3(d[0], d[1], d[2]),
                    shape.speed(),
                    shape.range(),
                    shape.hitRadius(),
                    FireDamage.scale(owner, blueFire, shape.damage()),
                    shape.igniteSeconds(),
                    shape.blockIgniteRadius(),
                    shape.blockBudget(),
                    ramp,
                    shape.power());
            if (shape.dartsPerJab() > 1) {
                // The claw: every rod of the fan leaves the same (right) hand.
                double[] h = FireballBarrageCurve.handOrigin(
                        new double[] {owner.getEyePosition().x, owner.getEyePosition().y, owner.getEyePosition().z}, lookV);
                thrown.add(FireDartConstruct.throwDartFrom(owner, abilityId, params, life, new Vec3(h[0], h[1], h[2])));
            } else {
                thrown.add(FireDartConstruct.throwDart(owner, abilityId, params, life));
            }
        }
        // The jab's pop (the volley's own sound plays once, at the cast); later jabs a touch higher.
        FireCues.playBeat(level, owner, abilityId.toString(), Beat.JAB, 1.0f + 0.06f * (jab % 4));
        return thrown;
    }

    @Override
    protected void constructTick() {
        ServerPlayer owner = owner();
        if (shape == null || ramp == null || owner == null || !owner.isAlive()
                || owner.level() != level()) {
            discard();
            return;
        }
        setPos(owner.position()); // stay with the caster, so the flares below reach their viewers
        elapsed++;
        int due = FireballBarrageCurve.dueJabs(shape, nextJab, elapsed);
        for (int i = 0; i < due; i++) {
            throwJab(owner, abilityId(), shape, blueFire, ramp, nextJab);
            Vec3 look = owner.getLookAngle();
            Vec3 at = owner.getEyePosition().add(look.scale(FireProjectileConstruct.MUZZLE_OFFSET));
            if (shape.dartsPerJab() > 1) at = FireballBarrageVfx.handAt(owner.getEyePosition(), look);
            vfx().play(shape.dartsPerJab() > 1 ? FireballBarrageVfx.fanMuzzle(at, look, ramp)
                    : FireballBarrageVfx.muzzle(at, look, ramp, (float) Math.max(8.0, shape.fanHalfDegrees())));
            nextJab++;
        }
        if (nextJab >= shape.jabs()) discard();
    }

    /** A volley is a few ticks long and has no state worth restoring: never written to disk. */
    @Override
    public boolean shouldBeSaved() { return false; }
}
