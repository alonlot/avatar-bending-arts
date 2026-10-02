package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.TargetingMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.spawnCaster;

/**
 * Plan 1D task F2 (Amendment 2): the Minecraft-aware halves of the spec 5.2 Targeting
 * primitives - {@code cone}, {@code sphere}, {@code surfacePick}, {@code tether} - driven
 * against real entities and blocks. Their pure geometry is unit-tested in
 * {@code TargetingMathTest}; these check the wrappers (caster exclusion, line of sight,
 * bounding-box distance, hit face).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class TargetingGameTests {

    private TargetingGameTests() {}

    @GameTest(template = "empty", batch = "targeting")
    public static void coneHitsVisibleTargetsInFrontOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // A wall that hides the "covered" zombie but not the "ahead" one.
        for (int x = 5; x <= 7; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(x, y, 8, Blocks.STONE);
        }
        ServerPlayer caster = spawnCaster(helper, 8, 1, 3, 0f, 0f); // looking +Z
        LivingEntity ahead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 7));
        LivingEntity behind = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 0));
        LivingEntity offAxis = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 1, 8));
        LivingEntity covered = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 9));

        double range = 10;
        double half = 30;
        // Non-vacuity: the covered zombie IS geometrically inside the cone, so only the
        // line-of-sight rule can exclude it.
        helper.assertTrue(TargetingMath.inCone(v(caster.getEyePosition()), v(caster.getLookAngle()),
                        v(covered.getBoundingBox().getCenter()), range, half),
                "setup: the covered zombie must lie inside the cone geometrically");

        List<LivingEntity> hits = Targeting.cone(caster, range, half);

        helper.assertTrue(hits.contains(ahead), "the zombie straight ahead must be in the cone, got " + hits);
        helper.assertFalse(hits.contains(behind), "a zombie behind the caster must not be in the cone");
        helper.assertFalse(hits.contains(offAxis), "a zombie ~39 degrees off-axis is outside a 30 degree cone");
        helper.assertFalse(hits.contains(covered),
                "a zombie behind a wall must not be hit through cover (line of sight)");
        // (Caster exclusion is not asserted here: detached test casters are never added to the
        // level - see AbilityGameTestSupport#spawnCaster - so they could not be found anyway.)
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "targeting")
    public static void sphereMeasuresToTheBoundingBox(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        // The excluded entity (normally the caster) stands at the centre, well inside the radius.
        LivingEntity excluded = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 3));
        // Zombie centre is 2.0 blocks east of the sphere centre; its box (0.6 wide) starts 1.7 away.
        LivingEntity flank = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 3));
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 1, 3));
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 3))).add(0, 1.0, 0);

        List<LivingEntity> hits = Targeting.sphere(helper.getLevel(), centre, 1.9, excluded);

        helper.assertTrue(centre.distanceTo(flank.getBoundingBox().getCenter()) > 1.9,
                "setup: the flank zombie's centre must be outside the radius");
        helper.assertTrue(hits.contains(flank),
                "a zombie whose box edge is within the radius must be hit, got " + hits);
        helper.assertFalse(hits.contains(far), "a zombie 8 blocks away must not be hit");
        helper.assertFalse(hits.contains(excluded), "the excluded entity must not be hit");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "targeting")
    public static void surfacePickUsesTheHitFaceOnAPositiveXWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(6, 1, 3, Blocks.STONE);
        helper.setBlock(6, 2, 3, Blocks.STONE);
        ServerPlayer caster = spawnCaster(helper, 2, 1, 3, -90f, 0f); // looking +X

        Targeting.SurfacePick pick = Targeting.surfacePick(caster, 10);

        helper.assertTrue(pick != null, "looking at a wall 4 blocks away must pick a surface");
        helper.assertTrue(pick.surface().equals(helper.absolutePos(new BlockPos(6, 2, 3))),
                "the surface must be the wall block, got " + pick.surface());
        helper.assertTrue(pick.face() == Direction.WEST, "the hit face must be WEST, got " + pick.face());
        helper.assertTrue(pick.adjacent().equals(helper.absolutePos(new BlockPos(5, 2, 3))),
                "the adjacent spot must be on the near side of the wall, got " + pick.adjacent());

        ServerPlayer skyward = spawnCaster(helper, 10, 1, 3, 0f, -90f); // looking straight up
        helper.assertTrue(Targeting.surfacePick(skyward, 3) == null,
                "a ray that hits nothing within range must return null");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "targeting")
    public static void tetherPullsTowardTheAnchorWithinItsLength(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer anchor = spawnCaster(helper, 2, 1, 3, 0f, 0f);
        LivingEntity near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        LivingEntity mid = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 3));
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(14, 1, 3));

        Vec3 pullNear = Targeting.tether(anchor, near, 8, 0.6);
        Vec3 pullMid = Targeting.tether(anchor, mid, 8, 0.6);
        Vec3 pullFar = Targeting.tether(anchor, far, 8, 0.6);

        helper.assertTrue(pullNear.equals(Vec3.ZERO), "within slack there is no pull, got " + pullNear);
        helper.assertTrue(pullMid.x < 0 && Math.abs(pullMid.z) < 1e-9,
                "a target 6 blocks east must be pulled west, toward the anchor, got " + pullMid);
        helper.assertTrue(pullFar.equals(Vec3.ZERO), "beyond maxLength the tether has snapped, got " + pullFar);
        helper.succeed();
    }

    private static TargetingMath.Vec v(Vec3 vec) {
        return new TargetingMath.Vec(vec.x, vec.y, vec.z);
    }
}
