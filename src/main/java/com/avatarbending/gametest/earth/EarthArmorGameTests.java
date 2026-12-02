package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.earth.EarthArmorItem;
import com.avatarbending.registry.EarthArmorMaterials;
import com.avatarbending.registry.EarthItems;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Earth spec 5: the eleven armor materials, 39 pieces, and their worn and sculpted art. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthArmorGameTests {
    private EarthArmorGameTests() {}

    private static boolean registered(String id) {
        return ForgeRegistries.ITEMS.containsKey(new ResourceLocation(AvatarBending.MODID, id));
    }

    private static boolean resource(String path) {
        try (InputStream in = EarthArmorGameTests.class.getResourceAsStream(path)) {
            return in != null;
        } catch (Exception e) {
            return false;
        }
    }

    @GameTest(template = "empty", batch = "earth_armor")
    public static void benderSetHasNoBootsByDesign(GameTestHelper helper) {
        helper.assertTrue(registered("earth_army_bender_helmet"), "bender helmet missing");
        helper.assertTrue(registered("earth_army_bender_chestplate"), "bender chestplate missing");
        helper.assertTrue(registered("earth_army_bender_leggings"), "bender leggings missing");
        helper.assertFalse(registered("earth_army_bender_boots"),
                "earth spec 5: the bender set's boots slot is empty by design (bare feet)");
        helper.assertTrue(registered("earth_army_nonbender_boots"), "earth spec 5: the nonbender set wears boots");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_armor")
    public static void nonbenderIsMoreHeavilyProtectedThanBender(GameTestHelper helper) {
        int bender = 0, nonbender = 0;
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            bender += EarthArmorMaterials.EARTH_ARMY_BENDER.getDefenseForType(type);
            nonbender += EarthArmorMaterials.EARTH_ARMY_NONBENDER.getDefenseForType(type);
        }
        helper.assertTrue(nonbender > bender, "spec 5: the nonbender set is more heavily protected ("
                + nonbender + " vs " + bender + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_armor")
    public static void conicalStrawHatIsTheFarmerHelmet(GameTestHelper helper) {
        Item hat = EarthItems.CONICAL_STRAW_HAT.get();
        helper.assertTrue(hat instanceof ArmorItem armor
                        && armor.getMaterial() == EarthArmorMaterials.EARTH_FARMER
                        && armor.getType() == ArmorItem.Type.HELMET,
                "the conical straw hat must be the farmer set's helmet");
        helper.succeed();
    }

    /** Every earth armor piece has its worn sheet and icon on the classpath, and every material
     *  name carries the namespace (a bare name renders vanilla's purple missing texture). */
    @GameTest(template = "empty", batch = "earth_armor")
    public static void everyPieceHasItsWornTextureAndIcon(GameTestHelper helper) {
        int pieces = 0;
        for (var entry : ForgeRegistries.ITEMS.getEntries()) {
            if (!(entry.getValue() instanceof EarthArmorItem armor)) continue;
            pieces++;
            String name = armor.getMaterial().getName();
            helper.assertTrue(name.startsWith(AvatarBending.MODID + ":"), "material name without namespace: " + name);
            String material = name.substring(name.indexOf(':') + 1);
            int layer = armor.getType() == ArmorItem.Type.LEGGINGS ? 2 : 1;
            String sheet = "/assets/avatarbending/textures/models/armor/" + material + "_layer_" + layer + ".png";
            helper.assertTrue(resource(sheet), "missing worn sheet " + sheet);
            String id = entry.getKey().location().getPath();
            helper.assertTrue(resource("/assets/avatarbending/textures/item/" + id + ".png"), "missing icon for " + id);
            helper.assertTrue(resource("/assets/avatarbending/models/item/" + id + ".json"), "missing item model for " + id);
        }
        helper.assertTrue(pieces == 39, "earth spec 5: 39 armor pieces, found " + pieces);
        helper.succeed();
    }

    /** The sculpted helmets: the style exists in the generated geometry, and the item points the
     *  armor layer at a headgear texture that exists. */
    @GameTest(template = "empty", batch = "earth_armor")
    public static void sculptedHelmetsHaveGeometryAndTexture(GameTestHelper helper) {
        JsonObject styles;
        try (InputStream in = EarthArmorGameTests.class.getResourceAsStream("/assets/avatarbending/headgear/earth_headgear.json")) {
            helper.assertTrue(in != null, "headgear geometry JSON missing");
            styles = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("styles");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        int sculpted = 0;
        int garments = 0;
        for (var entry : ForgeRegistries.ITEMS.getEntries()) {
            if (!(entry.getValue() instanceof EarthArmorItem armor) || armor.style() == null) continue;
            if (armor.headgear() != null) sculpted++; else garments++;
            helper.assertTrue(styles.has(armor.style()), "no geometry for style " + armor.style());
            String tex = armor.getArmorTexture(new ItemStack(armor), null, armor.getEquipmentSlot(), null);
            ResourceLocation loc = new ResourceLocation(tex);
            helper.assertTrue(resource("/assets/" + loc.getNamespace() + "/" + loc.getPath()), "missing sculpted texture " + tex);
        }
        // five conical army helmets, the Royal Guard crested helm, the Dai Li hat, the Kyoshi headdress, the
        // straw hat, the sandbender hood, the Metal Clan open-faced cap
        helper.assertTrue(sculpted == 11, "expected 11 sculpted helmets, found " + sculpted);
        // garments (M6b): the sandbender robe, ten chest garments (lamellar cuirasses, Dai Li robe, Kyoshi
        // armour, farmer tunic, Metal Clan plate), eight sculpted leggings (Metal Clan greaves with the cable
        // spool) and three sculpted boots
        helper.assertTrue(garments == 22, "expected 22 sculpted garments, found " + garments);
        for (Item chest : new Item[] {EarthItems.EARTH_ARMY_BENDER_CHESTPLATE.get(), EarthItems.DAI_LI_CHESTPLATE.get(),
                EarthItems.KYOSHI_WARRIOR_CHESTPLATE.get(), EarthItems.EARTH_FARMER_CHESTPLATE.get(),
                EarthItems.METAL_CLAN_CHESTPLATE.get(), EarthItems.ROYAL_EARTHBENDER_GUARD_CHESTPLATE.get()}) {
            helper.assertTrue(((EarthArmorItem) chest).style() != null, "every set has a sculpted chest: " + chest);
        }
        helper.assertTrue(((EarthArmorItem) EarthItems.DAI_LI_HELMET.get()).headgear().equals("dai_li_hat"), "Dai Li hat style");
        helper.assertTrue("sandbender_hood".equals(((EarthArmorItem) EarthItems.SI_WONG_SANDBENDER_HELMET.get()).headgear()),
                "the sandbender wears a hood with goggles");
        helper.succeed();
    }

    // ---- plan Task 3: set effects driven through real damage ----
    private static DamageSource fireFrom(GameTestHelper helper, Vec3 from) {
        var holder = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.IN_FIRE);
        // A positioned source with no causing entity: in_fire never scales with difficulty then.
        return new DamageSource(holder, from);
    }

    private static float damageTaken(ServerPlayer player, DamageSource source, float amount) {
        float before = player.getHealth();
        player.hurt(source, amount);
        return before - player.getHealth();
    }

    @GameTest(template = "empty", batch = "earth_armor")
    public static void raisedBenderHelmetBlocksFrontalFire(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer raised = EarthEquipmentTestSupport.detached(helper, 3.5, 1, 2.5, 0f, 0f);
        ServerPlayer open = EarthEquipmentTestSupport.detached(helper, 11.5, 1, 2.5, 0f, 0f);
        raised.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        open.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        raised.setShiftKeyDown(true);   // the "raise helmet" pose

        float shielded = damageTaken(raised, fireFrom(helper, raised.position().add(0, 1.5, 3)), 10f);
        float unshielded = damageTaken(open, fireFrom(helper, open.position().add(0, 1.5, 3)), 10f);

        helper.assertTrue(shielded > 0f, "some fire still gets through");
        helper.assertTrue(shielded < unshielded * 0.7f,
                "a raised bender helmet must cut frontal fire (" + shielded + " vs " + unshielded + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_armor")
    public static void raisedHelmetDoesNothingAgainstFireFromBehind(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer raised = EarthEquipmentTestSupport.detached(helper, 3.5, 1, 6.5, 0f, 0f);
        ServerPlayer open = EarthEquipmentTestSupport.detached(helper, 11.5, 1, 6.5, 0f, 0f);
        raised.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        open.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.EARTH_ARMY_BENDER_HELMET.get()));
        raised.setShiftKeyDown(true);

        float behindRaised = damageTaken(raised, fireFrom(helper, raised.position().add(0, 1.5, -3)), 10f);
        float behindOpen = damageTaken(open, fireFrom(helper, open.position().add(0, 1.5, -3)), 10f);

        helper.assertTrue(Math.abs(behindRaised - behindOpen) < 0.001f,
                "the helmet only shields the front (" + behindRaised + " vs " + behindOpen + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_armor")
    public static void kyoshiWarriorTurnsAFrontalBlowBack(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer facing = EarthEquipmentTestSupport.networked(helper, 2.5, 1, 2.5, 0f, 0f);
        ServerPlayer turned = EarthEquipmentTestSupport.networked(helper, 11.5, 1, 6.5, 0f, 0f);
        for (ServerPlayer p : new ServerPlayer[]{facing, turned}) {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.KYOSHI_WARRIOR_HELMET.get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(EarthItems.KYOSHI_WARRIOR_CHESTPLATE.get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(EarthItems.KYOSHI_WARRIOR_LEGGINGS.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(EarthItems.KYOSHI_WARRIOR_BOOTS.get()));
        }
        Zombie ahead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        Zombie behind = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(11, 1, 4));

        float frontTaken = damageTaken(facing, facing.damageSources().mobAttack(ahead), 8f);
        float backTaken = damageTaken(turned, turned.damageSources().mobAttack(behind), 8f);

        helper.assertTrue(frontTaken < backTaken,
                "a frontal blow is turned (" + frontTaken + " vs " + backTaken + ")");
        helper.assertTrue(ahead.getHealth() < ahead.getMaxHealth(), "the frontal attacker takes its own force back");
        helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "an attacker from behind is not countered");
        helper.succeed();
    }
}
