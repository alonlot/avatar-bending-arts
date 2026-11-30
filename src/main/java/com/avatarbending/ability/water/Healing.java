package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.HealingRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.HealingConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * #14 Healing (Master - the healing-hut trial, spec 2.2). Canon: <i>healing</i>; <i>watery
 * glove</i>; <i>body temperature control</i>; <i>spirit water</i>.
 * <ul>
 *   <li>L (tap or hold): the watery glove - water rises from the source onto both palms and heals
 *       the bender over a channel ({@link HealingRules}); a full hold heals four times a tap. Half
 *       again with the hands in water; it thaws a freezing body. The silvery-blue glow.</li>
 *   <li>R: heal a targeted ally - players and NPC allies (D5); never a hostile.</li>
 *   <li>shift: cleanse - remove poison, wither and the brainwashing/confusion debuff from the ally
 *       looked at, else from yourself. Nothing else is removed.</li>
 *   <li>Spirit water: with a vial of Spirit Oasis water in either hand, L or R pours it into the
 *       glove - the vial is used up and the channel heals three times as much and also cleanses.</li>
 * </ul>
 * Canon limits are mechanical limits: health, frozen ticks and those three effects, nothing else.
 * It <b>cannot restore severed bending</b> - this family never reads or writes a bender's element
 * (the mod has no severing at all, spec 2.3). Animation reference: both hands are submerged, then
 * lifted with the water clinging to the palms; slow circular passes travel along the limb
 * following a chi path; almost no lower-body movement, long even breath (clips
 * {@code water_healing_*}, WaterAnimations). Katara at the creek; Yagoda's class.
 */
public final class Healing extends WaterAbility {
    public static final Spec GLOVE = new Spec("healing", AbilityVariant.PRIMARY, 12f, 40, WaterPhase.LIQUID);
    public static final Spec ALLY = new Spec("healing_ally", AbilityVariant.MODIFIER, 14f, 60, WaterPhase.LIQUID);
    public static final Spec CLEANSE = new Spec("healing_cleanse", AbilityVariant.SHIFT, 10f, 80, WaterPhase.LIQUID);
    public static final double REACH = 8;
    /** Plan B's vial of Spirit Oasis water (water spec 5), recognised by item id. */
    public static final ResourceLocation SPIRIT_VIAL_ID = new ResourceLocation(AvatarBending.MODID, "spirit_oasis_vial");

    private static volatile Predicate<ItemStack> spiritWater = Healing::isSpiritVialById;

    public Healing(Spec spec) { super(spec); }

    public static List<WaterAbility> variants() {
        return List.of(new Healing(GLOVE), new Healing(ALLY), new Healing(CLEANSE));
    }

    /** Which stacks are Spirit Oasis water. A seam (as WaterPlanHooks) so tests can stand one in. */
    public static Predicate<ItemStack> setSpiritWaterCheck(@Nullable Predicate<ItemStack> check) {
        Predicate<ItemStack> previous = spiritWater;
        spiritWater = check == null ? Healing::isSpiritVialById : check;
        return previous;
    }

    private static boolean isSpiritVialById(ItemStack stack) {
        return !stack.isEmpty() && SPIRIT_VIAL_ID.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3[] hands = MasterBody.hands(player);
        WaterSoundCues.playFamily(level, player.position(), "healing", "windup", 0.8f);
        BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
        if (source != null) ctx.vfx().play(HealingVfx.draw(Vec3.atCenterOf(source), hands));
        switch (variant()) {
            case PRIMARY -> channel(ctx, power, HealingConstruct.Kind.GLOVE, player);
            case MODIFIER -> {
                LivingEntity ally = allyInSight(player);
                if (ally == null) {
                    ctx.vfx().play(HealingVfx.fizzle(hands));
                    return;
                }
                channel(ctx, power, HealingConstruct.Kind.ALLY, ally);
            }
            case SHIFT -> {
                LivingEntity ally = allyInSight(player);
                LivingEntity who = ally != null ? ally : player;
                cleanse(who);
                ctx.vfx().play(HealingVfx.cleanse(who));
                spawn(ctx, HealingConstruct.Kind.CLEANSE, who, 0f, HealingRules.pulses(HealingRules.MIN_CHANNEL_TICKS), false);
            }
        }
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.HEALING, 1f);
    }

    private void channel(AbilityContext ctx, WaterCast.Power power, HealingConstruct.Kind kind, LivingEntity who) {
        ServerPlayer player = ctx.player();
        boolean spirit = pourSpiritWater(player);
        boolean inWater = handsInWater(player);
        float total = HealingRules.total(kind == HealingConstruct.Kind.ALLY, ctx.charge(), inWater, spirit, power.scale());
        int pulses = HealingRules.pulses(HealingRules.channelTicks(ctx.charge()));
        if (spirit) cleanse(who);
        HealingConstruct glow = spawn(ctx, kind, who, total, pulses, spirit);
        glow.pulse(); // the first pulse lands as the water touches the body
    }

    private static HealingConstruct spawn(AbilityContext ctx, HealingConstruct.Kind kind, LivingEntity who,
                                          float total, int pulses, boolean spirit) {
        int life = Math.max(HealingRules.MIN_CHANNEL_TICKS, (pulses - 1) * HealingRules.PULSE_TICKS + 1);
        HealingConstruct c = WaterConstruct.spawnFor(ctx.player().serverLevel(), WaterEntities.HEALING.get(),
                ctx.player(), ctx.abilityId(), who.position(), life, WaterPhase.LIQUID, 0.6f);
        c.setup(kind, who, total, pulses, spirit);
        c.setDormant(StrikeTimer.strikeTicks(ctx.abilityId().getPath()));
        return c;
    }

    /** The ally looked at within {@link #REACH}: any living body that is not hostile by nature (D5). */
    @Nullable
    public static LivingEntity allyInSight(ServerPlayer player) {
        LivingEntity target = Targeting.raycastEntity(player, REACH);
        return target != null && HealingRules.mayHeal(target instanceof Enemy) ? target : null;
    }

    /** "Both hands are submerged": standing in water, or water at the feet or around the hands. */
    public static boolean handsInWater(ServerPlayer player) {
        if (player.isInWater()) return true;
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        for (BlockPos p : new BlockPos[] {feet, feet.below(), BlockPos.containing(MasterBody.between(MasterBody.hands(player)))}) {
            if (level.getBlockState(p).is(Blocks.WATER)) return true;
        }
        return false;
    }

    /** Pours a vial of Spirit Oasis water held in either hand into the glove: true if one was used. */
    static boolean pourSpiritWater(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.isEmpty() && spiritWater.test(held)) {
                held.shrink(1);
                if (held.isEmpty()) player.setItemInHand(hand, new ItemStack(Items.GLASS_BOTTLE));
                else if (!player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
                    player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
                }
                return true;
            }
        }
        return false;
    }

    public static void heal(LivingEntity who, float amount) { who.heal(Math.max(0f, amount)); }

    /** Poison, wither and the brainwashing / confusion debuff - and nothing else. */
    public static void cleanse(LivingEntity who) {
        who.removeEffect(MobEffects.POISON);
        who.removeEffect(MobEffects.WITHER);
        who.removeEffect(MobEffects.CONFUSION);
    }
}
