package com.avatarbending.item;

import com.avatarbending.registry.FireArmorMaterials;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 9: the material numbers (sanity against vanilla armor balance) and the armor
 * texture-path trap. Loads the real enum; its sound/ingredient suppliers are lazy, so no game
 * bootstrap is needed.
 */
class FireArmorMaterialsTest {
    private static final Path RES = Paths.get("src", "main", "resources", "assets");
    private static final ArmorItem.Type[] TYPES = ArmorItem.Type.values();

    private static int total(FireArmorMaterials m) {
        int t = 0;
        for (ArmorItem.Type ty : TYPES) t += m.getDefenseForType(ty);
        return t;
    }

    // ---------------------------------------------------------------- texture-path trap

    /**
     * Replicates Forge 47.4.23's HumanoidArmorLayer#getArmorResource: split the material name on
     * ':' (default namespace "minecraft"), build
     * "<ns>:textures/models/armor/<name>_layer_<1|2>.png" and parse it as a ResourceLocation.
     * The resulting asset must exist on disk under src/main/resources/assets/<ns>/<path>.
     */
    private static Path layerFile(FireArmorMaterials m, int layer) {
        String texture = m.getName();
        String domain = "minecraft";
        int idx = texture.indexOf(':');
        if (idx != -1) {
            domain = texture.substring(0, idx);
            texture = texture.substring(idx + 1);
        }
        ResourceLocation rl = new ResourceLocation(
                String.format(java.util.Locale.ROOT, "%s:textures/models/armor/%s_layer_%d.png", domain, texture, layer));
        return RES.resolve(rl.getNamespace()).resolve(rl.getPath());
    }

    @Test
    void everyMaterialNameIsNamespacedSoTheLayerTextureResolvesInOurNamespace() {
        for (FireArmorMaterials m : FireArmorMaterials.values()) {
            assertEquals("avatarbending:" + m.path(), m.getName(),
                    m + ": a bare getName() makes Forge look in assets/minecraft/ (purple armor)");
            assertEquals("avatarbending", new ResourceLocation(m.getName()).getNamespace(), m.toString());
        }
    }

    @Test
    void everyMaterialsWornLayerTextureExistsAtTheForgeComputedPath() {
        for (FireArmorMaterials m : FireArmorMaterials.values()) {
            Path l1 = layerFile(m, 1);
            assertTrue(Files.isRegularFile(l1), m + " layer 1 not found where Forge looks: " + l1);
            boolean hasLeggings = m.getDefenseForType(ArmorItem.Type.LEGGINGS) > 0;
            if (hasLeggings) {
                Path l2 = layerFile(m, 2);
                assertTrue(Files.isRegularFile(l2), m + " layer 2 (leggings) not found where Forge looks: " + l2);
            }
        }
    }

    @Test
    void fiveFullSetsAndTwoHelmetOnlyHeadpieces() {
        assertEquals(7, FireArmorMaterials.values().length);
        for (FireArmorMaterials m : new FireArmorMaterials[]{FireArmorMaterials.FIRE_LORD_HEADPIECE,
                FireArmorMaterials.CROWN_PRINCE_HEADPIECE}) {
            assertTrue(m.getDefenseForType(ArmorItem.Type.HELMET) > 0, m.toString());
            assertEquals(0, m.getDefenseForType(ArmorItem.Type.CHESTPLATE), m.toString());
            assertEquals(0, m.getDefenseForType(ArmorItem.Type.LEGGINGS), m.toString());
            assertEquals(0, m.getDefenseForType(ArmorItem.Type.BOOTS), m.toString());
        }
        assertNotEquals(FireArmorMaterials.FIRE_LORD_HEADPIECE.getName(),
                FireArmorMaterials.CROWN_PRINCE_HEADPIECE.getName(),
                "the two headpieces need separate textures, so separate material names");
    }

    // ---------------------------------------------------------------- numbers

    @Test
    void pinnedSetTotalsMatchTheBrief() {
        assertEquals(7, total(FireArmorMaterials.FIRE_ARMY_LIGHT));
        assertEquals(13, total(FireArmorMaterials.FIRE_ARMY_HEAVY));
        assertEquals(16, total(FireArmorMaterials.IMPERIAL_FIREBENDER));
        assertEquals(8, total(FireArmorMaterials.YUYAN_ARCHER));
        assertEquals(6, total(FireArmorMaterials.FIRE_SAGE));
        assertEquals(2, total(FireArmorMaterials.FIRE_LORD_HEADPIECE));
        assertEquals(2, total(FireArmorMaterials.CROWN_PRINCE_HEADPIECE));
    }

    @Test
    void noNegativeValuesAndToughnessAndKnockbackWithinVanillaRange() {
        for (FireArmorMaterials m : FireArmorMaterials.values()) {
            for (ArmorItem.Type t : TYPES) {
                assertTrue(m.getDefenseForType(t) >= 0, m + " " + t + " defense");
                assertTrue(m.getDurabilityForType(t) > 0, m + " " + t + " durability");
            }
            assertTrue(m.getEnchantmentValue() > 0, m + " enchantability");
            assertTrue(m.getToughness() >= 0f && m.getToughness() <= 3.0f, m + " toughness (vanilla max 3.0)");
            assertTrue(m.getKnockbackResistance() >= 0f && m.getKnockbackResistance() <= 0.1f,
                    m + " knockback resistance (vanilla max 0.1 per piece)");
            assertFalse(Float.isNaN(m.getToughness()) || Float.isNaN(m.getKnockbackResistance()), m.toString());
        }
    }

    @Test
    void heavyIsAtLeastLightAndImperialAtLeastHeavy() {
        FireArmorMaterials light = FireArmorMaterials.FIRE_ARMY_LIGHT, heavy = FireArmorMaterials.FIRE_ARMY_HEAVY,
                imperial = FireArmorMaterials.IMPERIAL_FIREBENDER;
        for (ArmorItem.Type t : TYPES) {
            assertTrue(heavy.getDefenseForType(t) >= light.getDefenseForType(t), "heavy < light for " + t);
            assertTrue(imperial.getDefenseForType(t) >= heavy.getDefenseForType(t), "imperial < heavy for " + t);
            assertTrue(heavy.getDurabilityForType(t) >= light.getDurabilityForType(t), "heavy durability < light for " + t);
            assertTrue(imperial.getDurabilityForType(t) >= heavy.getDurabilityForType(t), "imperial durability < heavy for " + t);
        }
        assertTrue(heavy.getToughness() >= light.getToughness());
        assertTrue(imperial.getToughness() >= heavy.getToughness());
        assertTrue(imperial.getKnockbackResistance() >= heavy.getKnockbackResistance());
    }

    @Test
    void noSetReachesDiamondAndHeavyStaysBelowIron() {
        // vanilla totals: iron 15, diamond 20
        for (FireArmorMaterials m : FireArmorMaterials.values()) {
            assertTrue(total(m) < 20, m + " must stay below diamond (20), is " + total(m));
            // vanilla diamond durability multiplier is 33
            assertTrue(m.durabilityMultiplier() < 33, m + " durability multiplier must stay below diamond (33)");
        }
        assertTrue(total(FireArmorMaterials.FIRE_ARMY_HEAVY) < 15, "heavy must stay below iron territory");
    }

    @Test
    void chestplateIsTheStrongestSlotOfEveryFullSet() {
        for (FireArmorMaterials m : FireArmorMaterials.values()) {
            if (m.getDefenseForType(ArmorItem.Type.CHESTPLATE) == 0) continue; // headpieces
            int chest = m.getDefenseForType(ArmorItem.Type.CHESTPLATE);
            for (ArmorItem.Type t : TYPES)
                assertTrue(chest >= m.getDefenseForType(t), m + " chest must be the highest slot, " + t + " is higher");
        }
    }
}
