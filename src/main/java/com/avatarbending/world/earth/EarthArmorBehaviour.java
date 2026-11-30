package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthArmorRule;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Earth armor (earth spec #15 L): the earth taken from the ground is worn as plates. Heavy
 * defence and fire resistance; reduced reach, attack speed and pace. When it ends the plates
 * fall away as constructs that land as real blocks (material conserving; phantom plates - taken
 * under a cap or constructs_only - vanish).
 *
 * <p>Ruling (armour numbers, Plan 3B Task 19): ARMOR +10, attack speed x0.7, entity and block
 * reach -1, movement x0.9, fire damage x0.25; integrity 6 per plate, every point of fire the
 * armour absorbs costs a point, at 0 it cracks off. Cost if wrong: tuning.
 */
public final class EarthArmorBehaviour implements StatusBehaviour {
    public static final String ABILITY_ID = "avatarbending:earth_armor";

    public record Shell(BlockState state, boolean phantom) {}

    static final UUID ARMOR_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e01");
    static final UUID ATTACK_SPEED_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e02");
    static final UUID ENTITY_REACH_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e03");
    static final UUID BLOCK_REACH_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e04");
    static final UUID SPEED_ID = UUID.fromString("9d1e4a70-2c5b-4f3e-8b6a-1a2b3c4d5e05");

    private static final Map<UUID, List<Shell>> SHELLS = new HashMap<>();
    private static final Map<UUID, Float> INTEGRITY = new HashMap<>();

    /** Called by the ability right before it applies the status. */
    public static void store(ServerPlayer player, List<Shell> shells) {
        SHELLS.put(player.getUUID(), List.copyOf(shells));
        INTEGRITY.put(player.getUUID(), (float) (shells.size() * EarthArmorRule.INTEGRITY_PER_BLOCK));
    }

    public static float integrity(ServerPlayer player) {
        return INTEGRITY.getOrDefault(player.getUUID(), 0f);
    }

    /** The plates currently worn (their count), for tests. */
    public static int plates(ServerPlayer player) {
        List<Shell> shells = SHELLS.get(player.getUUID());
        return shells == null ? 0 : shells.size();
    }

    /** Returns the fire damage that gets through; cracks the armor off when integrity runs out. */
    public static float absorbFire(ServerPlayer player, float amount) {
        float left = EarthArmorRule.integrityAfter(integrity(player), amount);
        INTEGRITY.put(player.getUUID(), left);
        float taken = EarthArmorRule.fireTaken(amount);
        EarthArmorVfx.fireHit(player.serverLevel(), player, material(player));
        if (left <= 0f) EarthStatuses.clear(player, EarthStatus.EARTH_ARMOR);
        return taken;
    }

    /** The plates' material: the first worn plate's block (stone when none are recorded). */
    static BlockState material(ServerPlayer player) {
        List<Shell> shells = SHELLS.get(player.getUUID());
        return shells == null || shells.isEmpty() ? Blocks.STONE.defaultBlockState() : shells.get(0).state();
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        modify(player, Attributes.ARMOR, ARMOR_ID, EarthArmorRule.ARMOR_BONUS, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, EarthArmorRule.ATTACK_SPEED_FACTOR, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modify(player, ForgeMod.ENTITY_REACH.get(), ENTITY_REACH_ID, EarthArmorRule.REACH_PENALTY, AttributeModifier.Operation.ADDITION);
        modify(player, ForgeMod.BLOCK_REACH.get(), BLOCK_REACH_ID, EarthArmorRule.REACH_PENALTY, AttributeModifier.Operation.ADDITION);
        modify(player, Attributes.MOVEMENT_SPEED, SPEED_ID, EarthArmorRule.SPEED_FACTOR, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void end(ServerPlayer player) {
        remove(player, Attributes.ARMOR, ARMOR_ID);
        remove(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID);
        remove(player, ForgeMod.ENTITY_REACH.get(), ENTITY_REACH_ID);
        remove(player, ForgeMod.BLOCK_REACH.get(), BLOCK_REACH_ID);
        remove(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
        INTEGRITY.remove(player.getUUID());
        List<Shell> shells = SHELLS.remove(player.getUUID());
        if (shells == null || shells.isEmpty()) return;
        for (int i = 0; i < shells.size(); i++) {
            Shell s = shells.get(i);
            double angle = i * (Math.PI * 2 / shells.size());
            Vec3 at = player.position().add(Math.cos(angle) * 0.9, 1.0, Math.sin(angle) * 0.9);
            EarthBlockConstruct plate = EarthBlockConstruct.create(player.serverLevel(), EarthEntities.EARTH_BLOCK.get(),
                    player, at, s.state(), ABILITY_ID, 100).fall();
            if (s.phantom()) plate.phantom();
        }
        EarthArmorVfx.shed(player.serverLevel(), player, shells.get(0).state());
        EarthSoundCues.play(player.serverLevel(), player.position(), EarthArmorVfx.FAMILY, "impact", 0.8f, 0.9f);
    }

    private static void modify(ServerPlayer p, Attribute attribute, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addTransientModifier(new AttributeModifier(id, "avatarbending earth armor", amount, op));
    }

    private static void remove(ServerPlayer p, Attribute attribute, UUID id) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst != null) inst.removeModifier(id);
    }
}
