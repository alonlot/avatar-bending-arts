package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth Armor's shift variant - canon <i>meteor fall</i>: drop from height onto a target with
 * massive force. Needs at least {@link EarthArmorRule#METEOR_MIN_DROP} open blocks below. Behaviour:
 * {@code MeteorFallBehaviour} (no fall damage, a strike within 4 blocks, a 3x3 crater).
 *
 * <p>Animation (earth spec #15): {@code earth_armor_meteor_fall} - both fists high overhead, then
 * hurled down into the dive; the client loops {@code earth_armor_meteor_dive} while the status lasts
 * and, when it ends on the ground, plays {@code earth_armor_meteor_land}: a full-depth horse stance,
 * both fists driven into the ground (ClientEarthStatuses).
 */
public class EarthArmorMeteorFall extends EarthAbility {
    public static final String WINDUP_CLIP = EarthArmor.WINDUP_CLIP;
    public static final String CLIP = "avatarbending:earth_armor_meteor_fall";
    public static final String DIVE_CLIP = "avatarbending:earth_armor_meteor_dive";
    public static final String LAND_CLIP = "avatarbending:earth_armor_meteor_land";
    public static final String TOO_LOW_KEY = "message.avatarbending.earth.meteor_too_low";
    static final int TICKS = 200;

    public EarthArmorMeteorFall() {
        super("earth_armor_meteor_fall", "earth_armor", AbilityVariant.SHIFT, MasteryTier.MASTER, 18f, 200);
    }

    /** Too close to the ground: refused before chi or cooldown is spent. */
    @Override
    public String precondition(ServerPlayer player) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
        for (int i = 1; i <= EarthArmorRule.METEOR_MIN_DROP; i++) {
            BlockPos below = feet.below(i);
            if (!player.level().getBlockState(below).getCollisionShape(player.level(), below).isEmpty()) {
                return TOO_LOW_KEY;
            }
        }
        return null;
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        String refusal = precondition(player);
        if (refusal != null) {
            if (player.connection != null) player.displayClientMessage(Component.translatable(refusal), true);
            return;
        }
        EarthStatuses.clear(player, EarthStatus.ROCK_SHOES);
        EarthStatuses.clear(player, EarthStatus.MAGNETIZATION);
        EarthStatuses.clear(player, EarthStatus.DUST_STEPPING);
        EarthStatuses.apply(player, EarthStatus.METEOR_FALL, TICKS, EarthCastContext.release(player));
        EarthSoundCues.play(player.serverLevel(), player.position(), familyPath(), "windup", 0.9f, 0.6f);
    }
}
