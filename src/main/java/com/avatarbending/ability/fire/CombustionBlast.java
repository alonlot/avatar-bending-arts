package com.avatarbending.ability.fire;

import com.avatarbending.core.fire.CombustionRules;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The effect of one combustion explosion on the world: damage and knockback with a distance falloff, fire on
 * what it hits, and, only while {@code mobGriefing} is on, a capped number of soft blocks removed through
 * {@link FireWorldEdit} (claims, spawn protection, the unbendable list and block entities all still apply).
 * Never uses vanilla {@code Explosion}: nothing here can break a block the fire rules would protect.
 */
public final class CombustionBlast {
    private CombustionBlast() {}

    /** Hardest block (destroy time) a blast will remove: stone yes, obsidian and iron no. */
    public static final float MAX_BLOCK_HARDNESS = 3.0f;

    /** What one blast did, for tests. */
    public record Result(int entitiesHurt, int blocksBroken) {}

    public static boolean mayGrief(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /**
     * @param hurtCaster true for a misfire (the caster is hurt like anyone else); false otherwise
     * @param blockBudget most blocks to remove (0 = none); ignored while mobGriefing is off
     */
    public static Result detonate(ServerLevel level, ServerPlayer caster, Vec3 centre, double radius, float damage,
                                  double knockback, int fireSeconds, boolean hurtCaster, int blockBudget) {
        int hurt = 0;
        AABB box = new AABB(centre, centre).inflate(radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (e == caster && !hurtCaster) continue;
            if (e.isSpectator()) continue;
            Vec3 near = closestPoint(e.getBoundingBox(), centre);
            double d = near.distanceTo(centre);
            float dmg = CombustionRules.damageAt(d, radius, damage);
            if (dmg <= 0f) continue;
            if (e == caster) e.invulnerableTime = 0; // a misfire right after the blow that caused it still lands in full
            // The caster's own blast carries no player as its cause: a player-caused hit on a player is refused when PvP is off.
            if (e.hurt(e == caster ? FireDamage.source(level, null, null) : FireDamage.source(level, null, caster), dmg)) {
                hurt++;
                if (fireSeconds > 0) e.setSecondsOnFire(fireSeconds);
                double kb = CombustionRules.knockbackAt(d, radius, knockback);
                Vec3 away = e.getBoundingBox().getCenter().subtract(centre);
                Vec3 flat = new Vec3(away.x, 0, away.z);
                flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 0) : flat.normalize();
                e.setDeltaMovement(e.getDeltaMovement().add(flat.x * kb, 0.25 + 0.35 * kb / Math.max(0.1, knockback), flat.z * kb));
                e.hurtMarked = true;
            }
        }
        int broken = mayGrief(level) && blockBudget > 0 ? breakBlocks(level, caster, centre, radius, blockBudget) : 0;
        return new Result(hurt, broken);
    }

    private static Vec3 closestPoint(AABB b, Vec3 p) {
        return new Vec3(Math.max(b.minX, Math.min(p.x, b.maxX)),
                Math.max(b.minY, Math.min(p.y, b.maxY)),
                Math.max(b.minZ, Math.min(p.z, b.maxZ)));
    }

    private static int breakBlocks(ServerLevel level, ServerPlayer caster, Vec3 centre, double radius, int cap) {
        BlockEditBudget budget = new BlockEditBudget(cap);
        int broken = 0;
        int r = (int) Math.ceil(radius);
        BlockPos c = BlockPos.containing(centre);
        // Nearest layers first, so a small budget carves the middle of the crater.
        for (int shell = 0; shell <= r && !budget.exhausted(); shell++) {
            for (int dx = -shell; dx <= shell; dx++) {
                for (int dy = -shell; dy <= shell; dy++) {
                    for (int dz = -shell; dz <= shell; dz++) {
                        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != shell) continue;
                        if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                        BlockPos pos = c.offset(dx, dy, dz);
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || !state.getFluidState().isEmpty()) continue;
                        float hardness = state.getDestroySpeed(level, pos);
                        if (hardness < 0f || hardness > MAX_BLOCK_HARDNESS) continue;
                        if (FireWorldEdit.breakBlock(level, caster, pos, state, budget)) broken++;
                        if (budget.exhausted()) return broken;
                    }
                }
            }
        }
        return broken;
    }
}
