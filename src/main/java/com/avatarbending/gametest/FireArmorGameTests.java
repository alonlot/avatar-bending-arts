package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Plan 1E Task 9: the 22 Fire Nation armor items against the real item registry and a real
 * (detached) {@link ServerPlayer}. Items are looked up by registry id, not by FireItems field,
 * so the tests describe the contract rather than the Java names.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireArmorGameTests {
    private static final String[] SETS = {"fire_army_light", "fire_army_heavy", "imperial_firebender",
            "yuyan_archer", "fire_sage"};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    private static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
            ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Section 5 headpieces: helmet only; each has its own material so each has its own texture. */
    private static final String[] REGALIA = {"fire_lord_headpiece", "crown_prince_headpiece"};
    /** Total armor points per full set, pinned from the Task 9 brief. */
    private static final int[] SET_TOTAL_DEFENSE = {7, 13, 16, 8, 6};

    private static ArmorItem armor(GameTestHelper helper, String name) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, name);
        helper.assertTrue(ForgeRegistries.ITEMS.containsKey(id), "item " + id + " is not registered");
        Item item = ForgeRegistries.ITEMS.getValue(id);
        helper.assertTrue(item instanceof ArmorItem, id + " must be an ArmorItem, was " + item);
        return (ArmorItem) item;
    }

    /** A real ServerPlayer without PlayerList placement (see FireFistsGameTests for why). */
    private static ServerPlayer newDetachedPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        return new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-armor-test"));
    }

    /**
     * Puts the stack in the slot the way the equipment pipeline does: sets the slot, then adds the
     * stack's attribute modifiers for that slot (LivingEntity#detectEquipmentUpdates does exactly
     * this on the next tick; a detached player is never ticked).
     */
    private static void equip(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        player.setItemSlot(slot, stack);
        player.getAttributes().addTransientAttributeModifiers(stack.getAttributeModifiers(slot));
    }

    // (a) 22 items exist, each an ArmorItem of the right slot, material and (namespaced) name
    @GameTest(template = "empty", batch = "firearmor")
    public static void allTwentyTwoArmorItemsAreRegisteredWithTheRightSlotAndMaterial(GameTestHelper helper) {
        int found = 0;
        for (String set : SETS) {
            ArmorMaterial material = null;
            for (int i = 0; i < 4; i++) {
                ArmorItem item = armor(helper, set + "_" + PIECES[i]);
                found++;
                helper.assertTrue(item.getType() == TYPES[i],
                        set + "_" + PIECES[i] + " has type " + item.getType() + ", expected " + TYPES[i]);
                helper.assertTrue(item.getEquipmentSlot() == SLOTS[i],
                        set + "_" + PIECES[i] + " equips to " + item.getEquipmentSlot() + ", expected " + SLOTS[i]);
                if (material == null) material = item.getMaterial();
                helper.assertTrue(item.getMaterial() == material,
                        "all four pieces of " + set + " must share one material");
                // THE texture-path trap: HumanoidArmorLayer looks in the namespace before the ':'.
                // A bare name resolves to minecraft:textures/models/armor/... -> purple armor.
                helper.assertTrue(item.getMaterial().getName().equals("avatarbending:" + set),
                        set + " material name must be exactly avatarbending:" + set
                                + ", was " + item.getMaterial().getName());
            }
        }
        for (String name : REGALIA) {
            ArmorItem item = armor(helper, name);
            found++;
            helper.assertTrue(item.getType() == ArmorItem.Type.HELMET, name + " must be a helmet-slot item");
            helper.assertTrue(item.getEquipmentSlot() == EquipmentSlot.HEAD, name + " must equip to the head");
            helper.assertTrue(item.getMaterial().getName().equals("avatarbending:" + name),
                    name + " material name must be exactly avatarbending:" + name
                            + ", was " + item.getMaterial().getName());
        }
        helper.assertTrue(found == 22, "expected 22 armor items, found " + found);
        helper.succeed();
    }

    // (a) nothing else is registered: exactly 22 fire ArmorItems (FireArmorMaterials) carry our
    // namespace, 4 per set + 2 regalia. Other elements' clothing (air robes, ...) is not counted.
    @GameTest(template = "empty", batch = "firearmor")
    public static void exactlyTwentyTwoArmorItemsCarryOurNamespace(GameTestHelper helper) {
        List<String> ours = new ArrayList<>();
        for (var entry : ForgeRegistries.ITEMS.getEntries()) {
            if (AvatarBending.MODID.equals(entry.getKey().location().getNamespace())
                    && entry.getValue() instanceof ArmorItem armor
                    && armor.getMaterial() instanceof com.avatarbending.registry.FireArmorMaterials) {
                ours.add(entry.getKey().location().toString());
            }
        }
        helper.assertTrue(ours.size() == 22, "expected exactly 22 avatarbending fire ArmorItems, found "
                + ours.size() + ": " + ours);
        helper.succeed();
    }

    // (a) equipped on a real player: the item's attribute modifiers give exactly the material's defense
    @GameTest(template = "empty", batch = "firearmor")
    public static void equippedPieceGrantsExactlyTheMaterialsDefenseAndToughness(GameTestHelper helper) {
        List<String> names = new ArrayList<>();
        for (String set : SETS) for (String piece : PIECES) names.add(set + "_" + piece);
        for (String r : REGALIA) names.add(r);

        for (String name : names) {
            ArmorItem item = armor(helper, name);
            ItemStack stack = new ItemStack(item);
            EquipmentSlot slot = item.getEquipmentSlot();
            ArmorMaterial material = item.getMaterial();
            ServerPlayer player = newDetachedPlayer(helper);
            double baseArmor = player.getAttributeValue(Attributes.ARMOR);
            double baseToughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            double baseKb = player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);

            equip(player, slot, stack);

            double gotArmor = player.getAttributeValue(Attributes.ARMOR) - baseArmor;
            double wantArmor = material.getDefenseForType(item.getType());
            helper.assertTrue(Math.abs(gotArmor - wantArmor) < 1e-6,
                    name + " grants " + gotArmor + " armor, material says " + wantArmor);
            helper.assertTrue(wantArmor > 0, name + " must give at least one armor point");
            helper.assertTrue(item.getDefense() == material.getDefenseForType(item.getType()),
                    name + " getDefense() disagrees with its material");
            double gotTough = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) - baseToughness;
            helper.assertTrue(Math.abs(gotTough - material.getToughness()) < 1e-6,
                    name + " grants " + gotTough + " toughness, material says " + material.getToughness());
            double gotKb = player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - baseKb;
            helper.assertTrue(Math.abs(gotKb - material.getKnockbackResistance()) < 1e-6,
                    name + " grants " + gotKb + " knockback resistance, material says "
                            + material.getKnockbackResistance());
            helper.assertTrue(player.getItemBySlot(slot).getItem() == item, name + " did not stay in its slot");
            helper.assertTrue(stack.getMaxDamage() == material.getDurabilityForType(item.getType()),
                    name + " max damage " + stack.getMaxDamage() + " != material durability");
        }
        helper.succeed();
    }

    // (a) a whole set worn together adds up to the pinned total (no piece lands in the wrong slot)
    @GameTest(template = "empty", batch = "firearmor")
    public static void aFullSetOnOnePlayerAddsUpToTheSetTotal(GameTestHelper helper) {
        for (int s = 0; s < SETS.length; s++) {
            ServerPlayer player = newDetachedPlayer(helper);
            double base = player.getAttributeValue(Attributes.ARMOR);
            for (int i = 0; i < 4; i++) {
                ArmorItem item = armor(helper, SETS[s] + "_" + PIECES[i]);
                equip(player, SLOTS[i], new ItemStack(item));
            }
            double got = player.getAttributeValue(Attributes.ARMOR) - base;
            helper.assertTrue(Math.abs(got - SET_TOTAL_DEFENSE[s]) < 1e-6,
                    SETS[s] + " full set grants " + got + " armor, expected " + SET_TOTAL_DEFENSE[s]);
        }
        helper.succeed();
    }

    // Fire spec section 4 lists the Fire Army light set as "fire-resistant". The narrowest honest
    // reading is the item property (the dropped item survives fire and lava, like netherite gear);
    // no damage reduction or set bonus is invented. No other set is marked.
    @GameTest(template = "empty", batch = "firearmor")
    public static void onlyTheFireArmyLightSetIsFireResistantAsAnItem(GameTestHelper helper) {
        for (String set : SETS) {
            for (String piece : PIECES) {
                Item item = armor(helper, set + "_" + piece);
                boolean expected = set.equals("fire_army_light");
                helper.assertTrue(item.isFireResistant() == expected,
                        set + "_" + piece + " isFireResistant()=" + item.isFireResistant() + ", expected " + expected);
            }
        }
        for (String r : REGALIA) {
            helper.assertFalse(armor(helper, r).isFireResistant(), r + " must not be fire resistant");
        }
        helper.succeed();
    }

    // Repair uses vanilla items only (nothing to craft from a mod item that does not exist yet)
    @GameTest(template = "empty", batch = "firearmor")
    public static void everyMaterialIsRepairedWithAVanillaItem(GameTestHelper helper) {
        List<String> names = new ArrayList<>();
        for (String set : SETS) names.add(set + "_helmet");
        for (String r : REGALIA) names.add(r);
        for (String name : names) {
            ArmorItem item = armor(helper, name);
            ItemStack[] options = item.getMaterial().getRepairIngredient().getItems();
            helper.assertTrue(options.length > 0, name + " has an empty repair ingredient");
            for (ItemStack option : options) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(option.getItem());
                helper.assertTrue(key != null && "minecraft".equals(key.getNamespace()),
                        name + " repair ingredient " + key + " is not a vanilla item");
            }
        }
        helper.succeed();
    }
}
