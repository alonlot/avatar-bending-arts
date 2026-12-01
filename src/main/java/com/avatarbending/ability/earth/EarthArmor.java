package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthArmorBehaviour;
import com.avatarbending.world.earth.EarthArmorVfx;
import com.avatarbending.world.earth.EarthCastContext;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthScheduler;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Earth spec ability 15, <b>Earth Armor</b> - canon <i>earth armor</i>: mould rock, pebbles or
 * crystal from the surrounding ground around the body. Heavy fire resistance, reduced reach, attack
 * speed and pace (the canon trade). L again sheds it; the plates fall back as real blocks. Aang in
 * crystal armour: the plates are the block of the ground the bender stands on (amethyst ground gives
 * crystal plates). Behaviour: {@link EarthArmorBehaviour}; the plates are drawn on the body by the
 * client's ArmorPlatesLayer, and while they are worn every clip plays at reduced range
 * ({@link EarthArmorRule#rangeScale}).
 *
 * <p>Animation (earth spec #15, Hung Gar crane): {@code earth_armor_windup} - weight on one leg, the
 * other knee up, arms open like wings; {@code earth_armor_plating} - the arms sweep high, the foot
 * stamps down and the forearms are crossed hard over the chest on the beat ({@link #STRIKE_SECONDS}:
 * the four torn-up plates arrive at the body and clap on, a dust ring and a thump).
 */
public class EarthArmor extends EarthAbility {
    public static final String WINDUP_CLIP = "avatarbending:earth_armor_windup";
    public static final String RELEASE_CLIP = "avatarbending:earth_armor_plating";
    /** Seconds into the plating clip where the forearms are crossed over the chest. */
    public static final float STRIKE_SECONDS = EarthArmorRule.ASSEMBLE_TICKS / 20f;
    static final int BASE_TICKS = 1200;
    static final int MAX_TICKS = 3600;

    public EarthArmor() {
        super("earth_armor", "earth_armor", AbilityVariant.PRIMARY, MasteryTier.MASTER, 16f, 300);
    }

    @Override
    public boolean isToggleOff(ServerPlayer player) {
        return EarthStatuses.has(player, EarthStatus.EARTH_ARMOR);
    }

    /** No bendable ground within reach: refused before chi or cooldown is spent. */
    @Override
    public String precondition(ServerPlayer player) {
        try (EarthEditSession s = EarthWorldEdit.begin(player.serverLevel(), player, id(), 1)) {
            return EarthTargets.bendableSurfaceAround(player, s, 3, 1).isEmpty() ? EarthCastGate.NO_EARTH_KEY : null;
        }
    }

    @Override
    protected void perform(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        if (EarthStatuses.has(player, EarthStatus.EARTH_ARMOR)) {
            EarthStatuses.clear(player, EarthStatus.EARTH_ARMOR);
            return;
        }
        List<EarthArmorBehaviour.Shell> shells = new ArrayList<>();
        Vec3 body = player.position().add(0, 1.0, 0);
        try (EarthEditSession s = EarthWorldEdit.begin(level, player, id(), EarthArmorRule.MAX_BLOCKS)) {
            List<BlockPos> sources = EarthTargets.bendableSurfaceAround(player, s, 3, EarthArmorRule.MAX_BLOCKS);
            for (BlockPos p : sources) {
                EarthEditSession.Take t = s.take(p, Direction.UP);
                if (!t.construct()) continue;
                int n = shells.size();
                shells.add(new EarthArmorBehaviour.Shell(t.state(), t.phantom()));
                EarthArmorVfx.tearPlate(level, p, t.state());
                // The plate spirals up out of the ground into the chest, arriving on the clap.
                double angle = n * (Math.PI / 2) + Math.PI / 4;
                Vec3 target = body.add(Math.cos(angle) * 0.4, (n % 2 == 0 ? 0.25 : -0.15), Math.sin(angle) * 0.4);
                EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), player, Vec3.atCenterOf(p),
                        t.state(), id(), EarthArmorRule.ASSEMBLE_TICKS + 20)
                        .converge(target, EarthArmorRule.ASSEMBLE_TICKS, 0.5f);
            }
        }
        if (shells.isEmpty()) {
            // The gate's precondition normally refuses first; this is the race where the ground went away.
            EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.4f, 0.6f);
            return;
        }
        EarthArmorBehaviour.store(player, shells);
        EarthStatuses.apply(player, EarthStatus.EARTH_ARMOR,
                EarthRules.scaledTicks(BASE_TICKS, EarthCastContext.release(player), MAX_TICKS), shells.size());
        EarthSoundCues.play(level, player.position(), familyPath(), "windup", 0.9f, 0.8f);
        var ground = shells.get(0).state();
        EarthScheduler.schedule(level, EarthArmorRule.ASSEMBLE_TICKS, () -> {
            if (!player.isRemoved() && EarthStatuses.has(player, EarthStatus.EARTH_ARMOR)) {
                EarthArmorVfx.clap(level, player, ground);
                EarthSoundCues.play(level, player.position(), familyPath(), "release", 1.0f, 0.8f);
            }
        });
    }
}
