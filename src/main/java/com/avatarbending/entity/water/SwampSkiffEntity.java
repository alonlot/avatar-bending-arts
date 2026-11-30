package com.avatarbending.entity.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.SkiffRules;
import com.avatarbending.item.water.GearSounds;
import com.avatarbending.registry.WaterItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Foggy Swamp skiff (water spec 5, ruling B-12): a flat-bottomed boat (vanilla bamboo-raft
 * hull, its own swamp-wood texture) that a waterbender propels faster than a vanilla boat.
 * Vanilla boats are simulated by the controlling client, so the thrust applies wherever this
 * instance is locally controlled.
 */
public class SwampSkiffEntity extends Boat {
    public SwampSkiffEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level);
        setVariant(Boat.Type.BAMBOO);
    }

    @Override
    public void tick() {
        super.tick();
        if (isControlledByLocalInstance() && getControllingPassenger() instanceof Player rider) applyBendingThrust(rider);
    }

    /**
     * One tick of the rider's bending thrust ({@link SkiffRules}): scales the horizontal motion
     * when the rider bends water and the skiff floats on water. Returns true if it pushed.
     */
    public boolean applyBendingThrust(Player rider) {
        boolean bender = BenderData.of(rider).map(d -> d.state().bends(Element.WATER)).orElse(false);
        boolean onWater = level().getFluidState(blockPosition()).is(FluidTags.WATER)
                || level().getFluidState(blockPosition().below()).is(FluidTags.WATER);
        Vec3 motion = getDeltaMovement();
        double speed = motion.horizontalDistance();
        double boosted = SkiffRules.boostedSpeed(speed, bender, onWater);
        if (boosted <= speed || speed <= 1.0e-4) return false;
        double k = boosted / speed;
        setDeltaMovement(motion.x * k, motion.y, motion.z * k);
        return true;
    }

    @Override
    public Item getDropItem() {
        return WaterItems.SWAMP_SKIFF.get();
    }

    @Override
    protected SoundEvent getPaddleSound() {
        SoundEvent paddle = GearSounds.resolve(GearSounds.SKIFF_PADDLE);
        return paddle != null ? paddle : super.getPaddleSound();
    }
}
