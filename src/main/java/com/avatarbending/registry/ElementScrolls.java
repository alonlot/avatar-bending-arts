package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.item.ScrollItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Scrolls for every water, earth and air family root the element specs name (NPC/Avatar spec 4;
 * fire's live in {@code FireItems}). A scroll whose family is not in the build yet is inert and
 * says so (existing {@link ScrollItem} behaviour); it becomes live when its element lane merges.
 * Element lanes must not register {@code scroll_<family>} items themselves (ruling N-5).
 */
public final class ElementScrolls {
    public record Entry(String family, Element element, MasteryTier tier, RegistryObject<Item> item) {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AvatarBending.MODID);
    private static final List<Entry> ENTRIES = new ArrayList<>();


    public static final RegistryObject<Item> SCROLL_STREAM_THE_WATER = registerScroll("scroll_stream_the_water", Element.WATER, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_WATER_BULLET = registerScroll("scroll_water_bullet", Element.WATER, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_WATER_WHIP = registerScroll("scroll_water_whip", Element.WATER, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_WATER_SHIELD = registerScroll("scroll_water_shield", Element.WATER, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_ICE_CLAWS = registerScroll("scroll_ice_claws", Element.WATER, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_WATER_CLOAK = registerScroll("scroll_water_cloak", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_ICE_SPEAR = registerScroll("scroll_ice_spear", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_ICE_PRISON = registerScroll("scroll_ice_prison", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_ICE_SLED = registerScroll("scroll_ice_sled", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_ICE_BREATH = registerScroll("scroll_ice_breath", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_WATER_SPOUT = registerScroll("scroll_water_spout", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_WATER_RINGS = registerScroll("scroll_water_rings", Element.WATER, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_PHASE_CHANGE = registerScroll("scroll_phase_change", Element.WATER, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_HEALING = registerScroll("scroll_healing", Element.WATER, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_PLANTBENDING = registerScroll("scroll_plantbending", Element.WATER, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_EARTH_FISTS = registerScroll("scroll_earth_fists", Element.EARTH, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_ROCK_COLUMN = registerScroll("scroll_rock_column", Element.EARTH, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_EARTH_WALL = registerScroll("scroll_earth_wall", Element.EARTH, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_EARTH_GAUNTLET = registerScroll("scroll_earth_gauntlet", Element.EARTH, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_EARTHQUAKE_STOMP = registerScroll("scroll_earthquake_stomp", Element.EARTH, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_SLAB_SHACKLES = registerScroll("scroll_slab_shackles", Element.EARTH, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_MIRE = registerScroll("scroll_mire", Element.EARTH, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_EARTH_WAVE = registerScroll("scroll_earth_wave", Element.EARTH, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_ROCK_GLOVES = registerScroll("scroll_rock_gloves", Element.EARTH, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_DUST_CLOUD = registerScroll("scroll_dust_cloud", Element.EARTH, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_SAND_SPOUT = registerScroll("scroll_sand_spout", Element.EARTH, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_SEISMIC_SENSE = registerScroll("scroll_seismic_sense", Element.EARTH, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_METALBENDING = registerScroll("scroll_metalbending", Element.EARTH, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_LAVABENDING = registerScroll("scroll_lavabending", Element.EARTH, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_EARTH_ARMOR = registerScroll("scroll_earth_armor", Element.EARTH, MasteryTier.MASTER);
    public static final RegistryObject<Item> SCROLL_AIR_BLAST = registerScroll("scroll_air_blast", Element.AIR, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_AIR_BALL = registerScroll("scroll_air_ball", Element.AIR, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_AIR_SHIELD = registerScroll("scroll_air_shield", Element.AIR, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_AIR_SWIPE = registerScroll("scroll_air_swipe", Element.AIR, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_AIR_PULL = registerScroll("scroll_air_pull", Element.AIR, MasteryTier.NOVICE);
    public static final RegistryObject<Item> SCROLL_WIND_RUN = registerScroll("scroll_wind_run", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_AIR_BOMB = registerScroll("scroll_air_bomb", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_BREATH_OF_WIND = registerScroll("scroll_breath_of_wind", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_DIRECTED_FUNNEL = registerScroll("scroll_directed_funnel", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_AIRCUPRESSURE = registerScroll("scroll_aircupressure", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_AIR_SCOOTER = registerScroll("scroll_air_scooter", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_AIR_SPOUT = registerScroll("scroll_air_spout", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_TORNADO = registerScroll("scroll_tornado", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_AIR_BLADES = registerScroll("scroll_air_blades", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_CONCUSSIVE_WAKE = registerScroll("scroll_concussive_wake", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_SPIRITUAL_PROJECTION = registerScroll("scroll_spiritual_projection", Element.AIR, MasteryTier.ADEPT);
    public static final RegistryObject<Item> SCROLL_YANGCHEN_SUFFOCATION = registerScroll("scroll_yangchen_suffocation", Element.AIR, MasteryTier.MASTER);

    private ElementScrolls() {}

    private static RegistryObject<Item> registerScroll(String itemName, Element element, MasteryTier tier) {
        String family = itemName.substring("scroll_".length());
        RegistryObject<Item> item = ITEMS.register(itemName,
                () -> new ScrollItem(new Item.Properties().stacksTo(1), AvatarBending.MODID + ":" + family));
        ENTRIES.add(new Entry(family, element, tier, item));
        return item;
    }

    public static List<Entry> entries() { return Collections.unmodifiableList(ENTRIES); }

    /** True for a scroll item registered here (not fire's). */
    public static boolean isElementScroll(Item item) {
        for (Entry e : ENTRIES) if (e.item().isPresent() && e.item().get() == item) return true;
        return false;
    }

    public static void register(IEventBus modBus) { ITEMS.register(modBus); }
}
