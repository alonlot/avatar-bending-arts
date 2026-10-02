package com.avatarbending.registry;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

/**
 * Armor materials for the Fire Nation sets (Plan 1E Task 9; the plan's "ModArmorMaterials",
 * renamed per Ruling R12). Values are plain constants - no client classes - so the numbers are
 * unit-testable and the class loads on a dedicated server.
 *
 * <p><b>Texture-path trap (verified against Forge 47.4.23's patched HumanoidArmorLayer):</b> the
 * worn-armor layer is looked up from {@link #getName()}. Forge's {@code getArmorResource} splits
 * the name on ':' and uses the left part as the resource namespace, defaulting to
 * {@code minecraft} when there is no colon. A bare {@code "fire_army_light"} therefore resolves to
 * {@code minecraft:textures/models/armor/fire_army_light_layer_1.png} (missing texture, purple
 * armor). The name MUST be {@code "avatarbending:<name>"}, which resolves to
 * {@code assets/avatarbending/textures/models/armor/<name>_layer_1.png} (and {@code _layer_2}
 * for the leggings slot). Guarded by FireArmorMaterialsTest and FireArmorGameTests.
 *
 * <p>Balance (vanilla totals: leather 7, gold 11, chainmail 12, iron 15, diamond/netherite 20):
 * light 7, heavy 13 (below iron), imperial 16 (above iron, below diamond; the elite tier),
 * yuyan 8, sage 6, headpieces 2 (a gold helmet). Toughness and knockback resistance stay at or
 * below vanilla maxima (3.0 / 0.1). No set bonuses.
 */
public enum FireArmorMaterials implements ArmorMaterial {
    // canon: "sleeveless leather robe" - the common, lightly armored set
    FIRE_ARMY_LIGHT("fire_army_light", 12, 1, 3, 2, 1, 9, () -> SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0f, 0.0f, () -> Ingredient.of(Items.LEATHER)),
    // canon: "cuirass, tassets ... flame crest" - the iconic heavier silhouette
    FIRE_ARMY_HEAVY("fire_army_heavy", 20, 2, 5, 4, 2, 12, () -> SoundEvents.ARMOR_EQUIP_IRON,
            1.0f, 0.05f, () -> Ingredient.of(Items.IRON_INGOT)),
    // canon: elite, "almost entirely red", bell-shaped by Azulon's reign
    IMPERIAL_FIREBENDER("imperial_firebender", 24, 3, 6, 5, 2, 18, () -> SoundEvents.ARMOR_EQUIP_GOLD,
            1.5f, 0.1f, () -> Ingredient.of(Items.GOLD_INGOT)),
    // canon: "short jacket, poofy trousers" - ranged, light and mobile
    YUYAN_ARCHER("yuyan_archer", 13, 1, 3, 2, 2, 11, () -> SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0f, 0.0f, () -> Ingredient.of(Items.LEATHER)),
    // canon: ceremonial robes, non-combat
    FIRE_SAGE("fire_sage", 10, 1, 2, 2, 1, 9, () -> SoundEvents.ARMOR_EQUIP_GENERIC,
            0.0f, 0.0f, () -> Ingredient.of(Items.RED_WOOL)),
    // Fire spec section 5. DEVIATION from the plan's single shared REGALIA material: the five-prong
    // and two-prong headpieces must look different, and the worn texture is chosen per material, so
    // each headpiece has its own. Helmet slot only; the other three slot values are unused.
    FIRE_LORD_HEADPIECE("fire_lord_headpiece", 15, 2, 0, 0, 0, 20, () -> SoundEvents.ARMOR_EQUIP_GOLD,
            0.0f, 0.0f, () -> Ingredient.of(Items.GOLD_INGOT)),
    CROWN_PRINCE_HEADPIECE("crown_prince_headpiece", 15, 2, 0, 0, 0, 20, () -> SoundEvents.ARMOR_EQUIP_GOLD,
            0.0f, 0.0f, () -> Ingredient.of(Items.GOLD_INGOT));

    /** Vanilla's per-slot base durability: helmet, chestplate, leggings, boots. */
    private static final int HELMET_BASE = 13, CHEST_BASE = 15, LEGS_BASE = 16, BOOTS_BASE = 11;

    private final String name;
    private final int durabilityMultiplier;
    private final int helmet, chest, legs, boots;
    private final int enchantmentValue;
    private final Supplier<SoundEvent> equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repairIngredient;

    FireArmorMaterials(String name, int durabilityMultiplier, int helmet, int chest, int legs, int boots,
                       int enchantmentValue, Supplier<SoundEvent> equipSound, float toughness,
                       float knockbackResistance, Supplier<Ingredient> repairIngredient) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.helmet = helmet;
        this.chest = chest;
        this.legs = legs;
        this.boots = boots;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
    }

    /** The bare path part, e.g. {@code fire_army_light}; {@link #getName()} adds the namespace. */
    public String path() {
        return name;
    }

    public int durabilityMultiplier() {
        return durabilityMultiplier;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> HELMET_BASE * durabilityMultiplier;
            case CHESTPLATE -> CHEST_BASE * durabilityMultiplier;
            case LEGGINGS -> LEGS_BASE * durabilityMultiplier;
            case BOOTS -> BOOTS_BASE * durabilityMultiplier;
        };
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case CHESTPLATE -> chest;
            case LEGGINGS -> legs;
            case BOOTS -> boots;
        };
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return equipSound.get();
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient.get();
    }

    /** Must be namespaced - see the class comment. */
    @Override
    public String getName() {
        return "avatarbending:" + name;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }
}
