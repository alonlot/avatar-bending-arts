package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Plan 2B's item and culture cues (docs/superpowers/sdd/water-gear/sound-ids.md, table C). Gear code
 * plays them only through here, by id, so it never depends on which class owns the water sound
 * catalog (coordinator ruling: lane-water's catalog registers these ids via ITEM_AND_CULTURE).
 * Server only: {@code playSound(null, ...)} broadcasts to nearby clients.
 */
public final class GearSounds {
    public static final String WATER_SKIN_FILL = "water.item.water_skin_fill";
    public static final String SPRING_DRAW = "water.item.spring_draw";
    public static final String VIAL_REVIVE = "water.item.vial_revive";
    public static final String BATTLE_CLUB_DISARM = "water.item.battle_club_disarm";
    public static final String JAW_BLADE_SENSE = "water.item.jaw_blade_sense";
    public static final String BOOMERANG_THROW = "water.item.boomerang_throw";
    public static final String BOOMERANG_CATCH = "water.item.boomerang_catch";
    public static final String FLOWER_STAR_THROW = "water.item.flower_star_throw";
    public static final String FLOWER_STAR_SHATTER = "water.item.flower_star_shatter";
    public static final String TANGLE_MINE_ARM = "water.item.tangle_mine_arm";
    public static final String TANGLE_MINE_BURST = "water.item.tangle_mine_burst";
    public static final String PUMP_SPRAY = "water.item.pump_spray";
    public static final String WOLF_SHIELD_THRUST = "water.item.wolf_shield_thrust";
    public static final String BETROTHAL_CARVE = "water.item.betrothal_carve";
    public static final String BETROTHAL_BOND = "water.item.betrothal_bond";
    public static final String BETROTHAL_PARTNER_FELL = "water.item.betrothal_partner_fell";
    public static final String SKIFF_PADDLE = "water.item.skiff_paddle";
    public static final String ICE_DODGING_START = "water.ice_dodging.start";
    public static final String ICE_DODGING_COLLISION = "water.ice_dodging.collision";
    public static final String ICE_DODGING_FINISH = "water.ice_dodging.finish";
    public static final String ICE_DODGING_MARK = "water.ice_dodging.mark";

    public static final List<String> ALL = List.of(WATER_SKIN_FILL, SPRING_DRAW, VIAL_REVIVE,
            BATTLE_CLUB_DISARM, JAW_BLADE_SENSE, BOOMERANG_THROW, BOOMERANG_CATCH, FLOWER_STAR_THROW,
            FLOWER_STAR_SHATTER, TANGLE_MINE_ARM, TANGLE_MINE_BURST, PUMP_SPRAY, WOLF_SHIELD_THRUST,
            BETROTHAL_CARVE, BETROTHAL_BOND, BETROTHAL_PARTNER_FELL, SKIFF_PADDLE, ICE_DODGING_START,
            ICE_DODGING_COLLISION, ICE_DODGING_FINISH, ICE_DODGING_MARK);

    private static final Set<String> LOGGED = new HashSet<>();

    private GearSounds() {}

    /** The registered event for a gear cue, or null (logged once at error level) if it is missing. */
    public static SoundEvent resolve(String cue) {
        SoundEvent e = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(AvatarBending.MODID, cue));
        if (e == null) {
            synchronized (LOGGED) {
                if (LOGGED.add(cue)) AvatarBending.LOGGER.error("Water gear sound {} is not registered", cue);
            }
        }
        return e;
    }

    public static void play(Level level, double x, double y, double z, String cue, float volume, float pitch) {
        if (level.isClientSide) return;
        SoundEvent e = resolve(cue);
        if (e != null) level.playSound(null, x, y, z, e, SoundSource.PLAYERS, volume, pitch);
    }

    public static void play(Entity at, String cue) {
        play(at.level(), at.getX(), at.getY(), at.getZ(), cue, 1f, 1f);
    }
}
