package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.entity.StilettoEntity;
import com.avatarbending.item.FireDaoItem;
import com.avatarbending.item.FlamingArrowItem;
import com.avatarbending.item.HeavyWeaponItem;
import com.avatarbending.item.StilettoItem;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.registry.FireItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Plan 1E Task 10: the eight Fire Nation weapon items (Fire spec section 5) and the thrown
 * stiletto entity, driven through the real registries, the real items and a real (detached)
 * {@link ServerPlayer}. Items are looked up by registry id, not by FireItems field, so the tests
 * state the contract rather than the Java names. Player construction copies
 * {@code ScrollAndEquipGameTests} (channel-less Connection, so sync and messages do not NPE).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FireWeaponGameTests {

    /** name, total modifier on ATTACK_DAMAGE, modifier on ATTACK_SPEED, ENTITY_REACH bonus (0 = none). */
    private record Melee(String name, double damage, double speed, double reach) {}

    // The intended stats. Iron tier adds 2.0 to the damage modifier (the player's base 1.0 comes on
    // top, so a dao hits for 5 total); speed modifier is added to the player's base 4.0.
    private static final Melee[] MELEE = {
            new Melee("fire_dao", 4.0, -2.2, 0.0),   // total 5, speed 1.8
            new Melee("dadao",    7.0, -2.8, 0.0),   // total 8, speed 1.2
            new Melee("spear",    5.0, -2.6, 1.0),   // total 6, speed 1.4, reach 4.0
            new Melee("jii",      6.0, -2.8, 1.0),   // total 7, speed 1.2, reach 4.0
            new Melee("kanabo",   9.0, -3.2, 0.0),   // total 10, speed 0.8
    };
    private static final double NETHERITE_SWORD_TOTAL_DAMAGE = 8.0;
    private static final double PLAYER_BASE_REACH = 3.0;

    private FireWeaponGameTests() {}

    // ------------------------------------------------------------------ helpers

    private static Item item(GameTestHelper helper, String name) {
        ResourceLocation id = new ResourceLocation(AvatarBending.MODID, name);
        helper.assertTrue(ForgeRegistries.ITEMS.containsKey(id), "item " + id + " is not registered");
        return ForgeRegistries.ITEMS.getValue(id);
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 12; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
    }

    private static ServerPlayer newPlayer(GameTestHelper helper, Element element) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-weapon-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BenderData data = BenderData.of(player).resolve().orElseThrow(
                () -> new IllegalStateException("BenderData capability missing on the test player"));
        if (element != Element.NONE) data.state().forceElement(element);
        return player;
    }

    /** Puts the weapon in the main hand and applies its modifiers the way the equipment pipeline would. */
    private static void wield(ServerPlayer player, ItemStack stack) {
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        player.getAttributes().addTransientAttributeModifiers(stack.getAttributeModifiers(EquipmentSlot.MAINHAND));
    }

    private static Pig spawnPig(GameTestHelper helper, double x, double z) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 1.0, z));
        pig.setHealth(pig.getMaxHealth());
        return pig;
    }

    private static double sum(java.util.Collection<AttributeModifier> mods) {
        double s = 0;
        for (AttributeModifier m : mods) s += m.getAmount();
        return s;
    }

    /** Only this test's own structure (tests of one batch run side by side in the same world). */
    private static AABB box(GameTestHelper helper) {
        Vec3 o = helper.absoluteVec(Vec3.ZERO);        // the 'empty' template is 16 x 6 x 12
        return new AABB(o, o.add(16, 6, 12)).inflate(1.5);
    }

    private static int itemEntitiesOf(GameTestHelper helper, Item item) {
        int n = 0;
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box(helper))) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
        }
        return n;
    }

    private static List<StilettoEntity> stilettosInWorld(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(StilettoEntity.class, box(helper));
    }

    /** Counts hurt attempts whose direct cause is this entity (hurt() runs LivingAttackEvent first, always). */
    private static final class HitCounter implements Consumer<LivingAttackEvent> {
        final Entity cause;
        final AtomicInteger hits = new AtomicInteger();
        HitCounter(Entity cause) { this.cause = cause; }
        @Override public void accept(LivingAttackEvent e) {
            if (e.getSource().getDirectEntity() == cause) hits.incrementAndGet();
        }
        void register() { MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingAttackEvent.class, this); }
        void unregister() { MinecraftForge.EVENT_BUS.unregister(this); }
    }

    private static StilettoEntity throwStilettoAt(GameTestHelper helper, ServerPlayer owner,
                                                   double x, double y, double z, Vec3 velocity) {
        StilettoEntity s = new StilettoEntity(helper.getLevel(), owner);
        s.setItem(new ItemStack(item(helper, "stiletto")));
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        s.setPos(at.x, at.y, at.z);
        s.setDeltaMovement(velocity);
        helper.getLevel().addFreshEntity(s);
        return s;
    }

    // ------------------------------------------------------------------ (a) registration

    @GameTest(template = "empty", batch = "fireweapon")
    public static void allEightWeaponItemsAreRegisteredWithTheRightTypes(GameTestHelper helper) {
        helper.assertTrue(item(helper, "fire_dao") instanceof FireDaoItem, "fire_dao must be a FireDaoItem");
        for (String n : new String[]{"dadao", "spear", "jii", "kanabo"}) {
            helper.assertTrue(item(helper, n) instanceof HeavyWeaponItem, n + " must be a HeavyWeaponItem");
        }
        Item bow = item(helper, "composite_bow");
        helper.assertTrue(bow instanceof BowItem, "composite_bow must be a BowItem so it can fire arrows");
        helper.assertTrue(new ItemStack(bow).getMaxDamage() == 400, "composite_bow durability must be 400");
        helper.assertTrue(new ItemStack(bow).getMaxStackSize() == 1, "a bow does not stack");
        Item arrow = item(helper, "flaming_arrow");
        helper.assertTrue(arrow instanceof FlamingArrowItem && arrow instanceof ArrowItem,
                "flaming_arrow must be an ArrowItem (FlamingArrowItem)");
        Item stiletto = item(helper, "stiletto");
        helper.assertTrue(stiletto instanceof StilettoItem, "stiletto must be a StilettoItem");
        helper.assertTrue(new ItemStack(stiletto).getMaxStackSize() == 16, "stilettos stack to 16");
        for (Melee m : MELEE) {
            ItemStack stack = new ItemStack(item(helper, m.name));
            helper.assertTrue(stack.isDamageableItem(), m.name + " must wear out (a damageable item)");
            helper.assertTrue(stack.getMaxDamage() == 250, m.name + " uses iron-tier durability, was " + stack.getMaxDamage());
        }
        helper.succeed();
    }

    // (a) the entity type: registered as avatarbending:stiletto, MISC, constructible, spawn packet carries the owner
    @GameTest(template = "empty", batch = "fireweapon")
    public static void stilettoEntityTypeIsRegisteredAndItsSpawnPacketCarriesTheOwner(GameTestHelper helper) {
        EntityType<StilettoEntity> type = FireEntities.STILETTO.get();
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        helper.assertTrue(new ResourceLocation(AvatarBending.MODID, "stiletto").equals(key),
                "stiletto entity registered as " + key);
        helper.assertTrue("entity.avatarbending.stiletto".equals(type.getDescriptionId()),
                "entity lang key was " + type.getDescriptionId());
        helper.assertTrue(type.getCategory() == MobCategory.MISC, "stiletto is a MISC entity");
        helper.assertTrue(type.create(helper.getLevel()) instanceof StilettoEntity,
                "the client factory path (EntityType#create) must build a StilettoEntity");

        ServerPlayer owner = newPlayer(helper, Element.NONE);
        StilettoEntity s = new StilettoEntity(helper.getLevel(), owner);
        var packet = s.getAddEntityPacket();
        helper.assertTrue(packet instanceof ClientboundAddEntityPacket,
                "spawn packet should be vanilla's (it carries the owner id), was " + packet.getClass());
        ClientboundAddEntityPacket add = (ClientboundAddEntityPacket) packet;
        helper.assertTrue(add.getType() == type, "spawn packet names entity type " + add.getType());
        helper.assertTrue(add.getData() == owner.getId(), "spawn packet owner id was " + add.getData()
                + ", expected " + owner.getId());
        helper.succeed();
    }

    // ------------------------------------------------------------------ (a) melee stats

    @GameTest(template = "empty", batch = "fireweapon")
    public static void meleeAttributeModifiersEqualTheIntendedConstants(GameTestHelper helper) {
        Attribute reach = ForgeMod.ENTITY_REACH.get();
        for (Melee m : MELEE) {
            Item it = item(helper, m.name);
            var mods = it.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND);
            helper.assertTrue(mods.get(Attributes.ATTACK_DAMAGE).size() == 1, m.name + " needs exactly one damage modifier");
            helper.assertTrue(Math.abs(sum(mods.get(Attributes.ATTACK_DAMAGE)) - m.damage) < 1e-5,
                    m.name + " damage modifier " + sum(mods.get(Attributes.ATTACK_DAMAGE)) + ", intended " + m.damage);
            helper.assertTrue(mods.get(Attributes.ATTACK_SPEED).size() == 1, m.name + " needs exactly one speed modifier");
            helper.assertTrue(Math.abs(sum(mods.get(Attributes.ATTACK_SPEED)) - m.speed) < 1e-5,
                    m.name + " speed modifier " + sum(mods.get(Attributes.ATTACK_SPEED)) + ", intended " + m.speed);
            for (AttributeModifier mod : mods.values()) {
                helper.assertTrue(mod.getOperation() == AttributeModifier.Operation.ADDITION,
                        m.name + " modifiers must all be ADDITION");
            }
            if (m.reach == 0.0) {
                helper.assertTrue(mods.get(reach).isEmpty(), m.name + " must not carry a reach modifier");
            } else {
                helper.assertTrue(mods.get(reach).size() == 1 && Math.abs(sum(mods.get(reach)) - m.reach) < 1e-5,
                        m.name + " reach modifier must be +" + m.reach + ", was " + mods.get(reach));
            }
            // Only the main hand carries stats.
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
                    EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                helper.assertTrue(it.getDefaultAttributeModifiers(slot).isEmpty(), m.name + " has modifiers in " + slot);
            }
            // Balance guard: only the kanabo (slow club) may out-hit a netherite sword's 8 per swing.
            double total = 1.0 + m.damage;
            if (!m.name.equals("kanabo")) {
                helper.assertTrue(total <= NETHERITE_SWORD_TOTAL_DAMAGE,
                        m.name + " total damage " + total + " exceeds a netherite sword's 8");
            } else {
                helper.assertTrue(total <= 10.0, "even the kanabo must not beat a netherite axe's 10");
            }
            helper.assertTrue(4.0 + m.speed < 1.6 + 0.3, m.name + " must not swing faster than a sword");
        }
        helper.succeed();
    }

    // The tooltip decides "base stat" vs "bonus" by modifier id; vanilla ids make it read as the weapon's own stats.
    @GameTest(template = "empty", batch = "fireweapon")
    public static void meleeStatsShowAsBaseValuesInTheTooltipNotAsBonuses(GameTestHelper helper) {
        ServerPlayer player = newPlayer(helper, Element.NONE);
        for (Melee m : MELEE) {
            List<Component> lines = new ItemStack(item(helper, m.name)).getTooltipLines(player, TooltipFlag.NORMAL);
            boolean sawDamageEquals = false;
            for (Component line : lines) {
                sawDamageEquals |= isBaseDamageLine(line);
            }
            helper.assertTrue(sawDamageEquals,
                    m.name + " damage must be shown as the weapon's own stat (vanilla base-damage modifier id)");
        }
        helper.succeed();
    }

    /** True if the component (or a sibling) is "attribute.modifier.equals.0" naming attack damage. */
    private static boolean isBaseDamageLine(Component line) {
        if (line.getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("attribute.modifier.equals.0")
                && tc.getArgs().length == 2 && tc.getArgs()[1] instanceof Component name
                && name.getContents() instanceof TranslatableContents nameKey
                && nameKey.getKey().equals("attribute.name.generic.attack_damage")) {
            return true;
        }
        for (Component sibling : line.getSiblings()) {
            if (isBaseDamageLine(sibling)) return true;
        }
        return false;
    }

    // The modifiers must actually reach a real player's attributes
    @GameTest(template = "empty", batch = "fireweapon")
    public static void wieldingAWeaponGivesTheRealPlayerItsDamageSpeedAndReach(GameTestHelper helper) {
        for (Melee m : MELEE) {
            ServerPlayer player = newPlayer(helper, Element.NONE);
            wield(player, new ItemStack(item(helper, m.name)));
            double dmg = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            helper.assertTrue(Math.abs(dmg - (1.0 + m.damage)) < 1e-5, m.name + " player damage " + dmg);
            double spd = player.getAttributeValue(Attributes.ATTACK_SPEED);
            helper.assertTrue(Math.abs(spd - (4.0 + m.speed)) < 1e-5, m.name + " player speed " + spd);
            double rch = player.getAttributeValue(ForgeMod.ENTITY_REACH.get());
            helper.assertTrue(Math.abs(rch - (PLAYER_BASE_REACH + m.reach)) < 1e-5, m.name + " player reach " + rch);
            helper.assertTrue(Math.abs(player.getEntityReach() - (PLAYER_BASE_REACH + m.reach)) < 1e-5,
                    m.name + " Forge getEntityReach() " + player.getEntityReach());
        }
        helper.succeed();
    }

    // Reach is real: Forge's server-side range check (canReachRaw, the one handleInteract uses) passes
    // for a target 3.75 blocks away only with a long-hafted weapon in hand.
    @GameTest(template = "empty", batch = "fireweapon")
    public static void spearAndJiiReachATargetThatOtherWeaponsCannot(GameTestHelper helper) {
        buildFloor(helper);
        Pig pig = spawnPig(helper, 7.0, 6.0);
        for (Melee m : MELEE) {
            ServerPlayer player = newPlayer(helper, Element.NONE);
            Vec3 feet = helper.absoluteVec(new Vec3(2.5, 1.0, 6.5));
            player.moveTo(feet.x, feet.y, feet.z, -90.0f, 0.0f);
            // The pig's near face is 3.75 blocks from the eye in x (0.72 more in y): 3.82 away, between
            // the base reach of 3.0 and a long-hafted weapon's 4.0.
            pig.setPos(helper.absoluteVec(new Vec3(6.7, 1.0, 6.5)));
            wield(player, new ItemStack(item(helper, m.name)));
            boolean reaches = player.canReachRaw(pig, 0.0);
            helper.assertTrue(reaches == (m.reach > 0.0), m.name + (reaches ? " reaches" : " does not reach")
                    + " a target 3.75 blocks away; expected " + (m.reach > 0.0));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void heavyWeaponWearsOutOnHitButCreativeSwingDoesNotBreakBlocks(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer player = newPlayer(helper, Element.NONE);
        Pig pig = spawnPig(helper, 8.0, 6.0);
        for (String n : new String[]{"dadao", "spear", "jii", "kanabo"}) {
            ItemStack stack = new ItemStack(item(helper, n));
            stack.getItem().hurtEnemy(stack, pig, player);
            helper.assertTrue(stack.getDamageValue() == 1, n + " must lose one durability per landed hit, was "
                    + stack.getDamageValue());
        }
        ItemStack kanabo = new ItemStack(item(helper, "kanabo"));
        player.setGameMode(GameType.CREATIVE);
        helper.assertFalse(kanabo.getItem().canAttackBlock(Blocks.STONE.defaultBlockState(), helper.getLevel(),
                BlockPos.ZERO, player), "a creative swing must not break blocks");
        helper.succeed();
    }

    // ------------------------------------------------------------------ (a) dao channeling

    /** Real Player#attack with a dao (or other weapon) in hand: returns {damage dealt, target burning ticks}. */
    private static double[] swing(GameTestHelper helper, Element element, Item weapon) {
        buildFloor(helper);
        ServerPlayer player = newPlayer(helper, element);
        Pig pig = spawnPig(helper, 8.0, 6.0);
        float before = pig.getHealth();
        wield(player, new ItemStack(weapon));
        player.attack(pig);
        return new double[]{before - pig.getHealth(), pig.getRemainingFireTicks()};
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void daoChannelsFirebendingForAFirebenderButNotForAnyoneElse(GameTestHelper helper) {
        Item dao = item(helper, "fire_dao");
        double[] none = swing(helper, Element.NONE, dao);
        double[] fire = swing(helper, Element.FIRE, dao);
        double[] water = swing(helper, Element.WATER, dao);
        helper.assertTrue(none[0] > 0.0, "the plain swing must damage the pig at all (was " + none[0] + ")");
        helper.assertTrue(Math.abs((fire[0] - none[0]) - FireDaoItem.CHANNELED_BONUS_DAMAGE) < 1e-3,
                "a firebender's dao hit must do exactly +" + FireDaoItem.CHANNELED_BONUS_DAMAGE
                        + " over a non-bender's: fire " + fire[0] + " vs none " + none[0]);
        helper.assertTrue(fire[1] > 0, "a firebender's dao hit must set the target on fire (ticks " + fire[1] + ")");
        helper.assertTrue(Math.abs(none[0] - water[0]) < 1e-3 && water[1] <= 0,
                "a waterbender's dao is only a sword: damage " + water[0] + " burn " + water[1]);
        helper.assertTrue(none[1] <= 0, "a non-bender's dao must not ignite (ticks " + none[1] + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void theDaoBonusNeedsADaoInHandAndAMeleeHit(GameTestHelper helper) {
        // A firebender holding an ordinary iron sword gets nothing extra
        double[] ironFire = swing(helper, Element.FIRE, Items.IRON_SWORD);
        double[] ironNone = swing(helper, Element.NONE, Items.IRON_SWORD);
        helper.assertTrue(Math.abs(ironFire[0] - ironNone[0]) < 1e-3 && ironFire[1] <= 0,
                "an iron sword must not channel: fire " + ironFire[0] + "/" + ironFire[1]
                        + " none " + ironNone[0] + "/" + ironNone[1]);
        // A firebender holding a dao but dealing non-melee damage (magic) gets nothing extra
        buildFloor(helper);
        ServerPlayer player = newPlayer(helper, Element.FIRE);
        wield(player, new ItemStack(item(helper, "fire_dao")));
        Pig pig = spawnPig(helper, 8.0, 6.0);
        float before = pig.getHealth();
        DamageSource magic = helper.getLevel().damageSources().indirectMagic(player, player);
        pig.hurt(magic, 3.0f);
        helper.assertTrue(Math.abs((before - pig.getHealth()) - 3.0) < 1e-3,
                "non-melee damage from a dao-wielding firebender must be unchanged, dealt " + (before - pig.getHealth()));
        helper.succeed();
    }

    // Ruling R26: the +2 is for a real melee swing only. Fire Fists deals its damage with
    // damageSources().playerAttack(player), the same damage type as a swing, so the type alone
    // cannot gate the bonus; AttackEntityEvent (fired by Player#attack) is the swing marker.

    /** What a hit of exactly {@code amount} on a fresh pig costs it. */
    private static double damageDealt(Pig pig, float before) {
        return before - pig.getHealth();
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void fireFistsStyleHurtWithADaoInHandGetsNoDaoBonus(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer player = newPlayer(helper, Element.FIRE);
        wield(player, new ItemStack(item(helper, "fire_dao")));
        Pig pig = spawnPig(helper, 8.0, 6.0);
        float before = pig.getHealth();
        // exactly what FireFists does to its target: playerAttack source, no Player#attack call
        pig.hurt(helper.getLevel().damageSources().playerAttack(player), 3.0f);
        helper.assertTrue(Math.abs(damageDealt(pig, before) - 3.0) < 1e-3,
                "a non-swing playerAttack hurt (Fire Fists) must not get the dao bonus, dealt " + damageDealt(pig, before));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void aRealDaoSwingGetsExactlyTheBonusAndOnlyForAFirebender(GameTestHelper helper) {
        Item dao = item(helper, "fire_dao");
        double[] none = swing(helper, Element.NONE, dao);
        double[] fire = swing(helper, Element.FIRE, dao);
        helper.assertTrue(none[0] > 0.0, "the plain swing must damage the pig (was " + none[0] + ")");
        helper.assertTrue(Math.abs((fire[0] - none[0]) - FireDaoItem.CHANNELED_BONUS_DAMAGE) < 1e-3,
                "a real swing by a firebender must do exactly +" + FireDaoItem.CHANNELED_BONUS_DAMAGE
                        + ": fire " + fire[0] + " none " + none[0]);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void theDaoSwingMarkerIsConsumedByTheHitItBelongsTo(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer player = newPlayer(helper, Element.FIRE);
        wield(player, new ItemStack(item(helper, "fire_dao")));
        Pig first = spawnPig(helper, 8.0, 6.0);
        Pig second = spawnPig(helper, 10.0, 6.0);
        float before = second.getHealth();
        player.attack(first); // consumes the marker
        // the swing is over: a later playerAttack hurt on anything, same tick, gets no bonus
        second.hurt(helper.getLevel().damageSources().playerAttack(player), 3.0f);
        helper.assertTrue(Math.abs(damageDealt(second, before) - 3.0) < 1e-3,
                "the marker must be single-use, a second hurt dealt " + damageDealt(second, before));
        // and a hurt of the same victim right after its own swing is not eligible either
        Pig third = spawnPig(helper, 6.0, 6.0);
        float beforeThird = third.getHealth();
        player.attack(third);
        float afterSwing = third.getHealth();
        third.invulnerableTime = 0;
        third.hurt(helper.getLevel().damageSources().playerAttack(player), 3.0f);
        helper.assertTrue(Math.abs((afterSwing - third.getHealth()) - 3.0) < 1e-3,
                "a hurt after the swing's own hit has been consumed must be unchanged, dealt "
                        + (afterSwing - third.getHealth()) + " (swing dealt " + (beforeThird - afterSwing) + ")");
        helper.succeed();
    }

    // ------------------------------------------------------------------ (a) bow and flaming arrow

    @GameTest(template = "empty", batch = "fireweapon")
    public static void flamingArrowIsAcceptedByBowsAndLeavesTheBowAsAnArrowSource(GameTestHelper helper) {
        // BowItem accepts only items in #minecraft:arrows
        ItemStack flaming = new ItemStack(item(helper, "flaming_arrow"), 3);
        helper.assertTrue(flaming.is(net.minecraft.tags.ItemTags.ARROWS),
                "flaming_arrow must be in the minecraft:arrows tag or no bow will fire it");
        for (Item bow : new Item[]{item(helper, "composite_bow"), Items.BOW}) {
            ServerPlayer player = newPlayer(helper, Element.NONE);
            player.getInventory().setItem(5, flaming.copy());
            ItemStack found = player.getProjectile(new ItemStack(bow));
            helper.assertTrue(found.is(flaming.getItem()),
                    "a player holding flaming arrows must have them chosen as ammunition by " + bow + ", got " + found);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void arrowsFromTheCompositeBowBurnOnlyWhenTheyAreFlaming(GameTestHelper helper) {
        buildFloor(helper);
        ServerLevel level = helper.getLevel();
        Item bow = item(helper, "composite_bow");
        ItemStack bowStack = new ItemStack(bow);
        int fullDraw = bow.getUseDuration(bowStack) - 20;      // remaining ticks => 20 ticks of draw

        // flaming arrow: spawns a burning arrow and consumes one
        ServerPlayer shooter = newPlayer(helper, Element.NONE);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 6.5));
        shooter.moveTo(at.x, at.y, at.z, -90.0f, 0.0f);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bowStack);
        ItemStack ammo = new ItemStack(item(helper, "flaming_arrow"), 3);
        shooter.getInventory().setItem(5, ammo);
        bow.releaseUsing(bowStack, level, shooter, fullDraw);
        List<Arrow> arrows = level.getEntitiesOfClass(Arrow.class, box(helper));
        helper.assertTrue(arrows.size() == 1, "firing must spawn one arrow, found " + arrows.size());
        helper.assertTrue(arrows.get(0).isOnFire() && arrows.get(0).getRemainingFireTicks() >= 20 * 60,
                "the arrow must be burning for its whole flight, ticks " + arrows.get(0).getRemainingFireTicks());
        helper.assertTrue(ammo.getCount() == 2, "one flaming arrow must be consumed, " + ammo.getCount() + " left");
        arrows.get(0).discard();

        // control: a plain arrow from the same bow is not burning (so the check above can fail)
        ServerPlayer shooter2 = newPlayer(helper, Element.NONE);
        shooter2.moveTo(at.x, at.y, at.z, -90.0f, 0.0f);
        ItemStack bowStack2 = new ItemStack(bow);
        shooter2.setItemInHand(InteractionHand.MAIN_HAND, bowStack2);
        shooter2.getInventory().setItem(5, new ItemStack(Items.ARROW, 3));
        bow.releaseUsing(bowStack2, level, shooter2, fullDraw);
        List<Arrow> plain = level.getEntitiesOfClass(Arrow.class, box(helper));
        helper.assertTrue(plain.size() == 1 && !plain.get(0).isOnFire(),
                "a plain arrow from the composite bow must not burn, arrows=" + plain.size());
        plain.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon", timeoutTicks = 100)
    public static void aFlamingArrowIgnitesWhatItHitsAndAPlainArrowDoesNot(GameTestHelper helper) {
        buildFloor(helper);
        ServerLevel level = helper.getLevel();
        ServerPlayer owner = newPlayer(helper, Element.NONE);
        Pig burnt = spawnPig(helper, 10.0, 3.0);
        Pig control = spawnPig(helper, 10.0, 8.0);
        AbstractArrow flaming = ((ArrowItem) item(helper, "flaming_arrow"))
                .createArrow(level, new ItemStack(item(helper, "flaming_arrow")), owner);
        AbstractArrow plain = ((ArrowItem) Items.ARROW).createArrow(level, new ItemStack(Items.ARROW), owner);
        shootAt(helper, flaming, 5.5, 1.45, 3.0);
        shootAt(helper, plain, 5.5, 1.45, 8.0);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(burnt.getHealth() < burnt.getMaxHealth(), "the flaming arrow must hit its pig");
            helper.assertTrue(control.getHealth() < control.getMaxHealth(), "the plain arrow must hit its pig");
            helper.assertTrue(burnt.isOnFire(), "the pig hit by the flaming arrow must be burning");
            helper.assertFalse(control.isOnFire(), "the pig hit by a plain arrow must not be burning");
            helper.succeed();
        });
    }

    private static void shootAt(GameTestHelper helper, AbstractArrow arrow, double x, double y, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        arrow.setPos(at.x, at.y, at.z);
        arrow.setDeltaMovement(1.2, 0, 0);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        helper.getLevel().addFreshEntity(arrow);
    }

    // ------------------------------------------------------------------ (a) stiletto behaviour

    @GameTest(template = "empty", batch = "fireweapon", timeoutTicks = 140)
    public static void stilettoDamagesATargetExactlyOnceServerSideAndLeavesOnePickup(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer owner = newPlayer(helper, Element.NONE);
        Pig pig = spawnPig(helper, 9.0, 6.0);
        float before = pig.getHealth();
        StilettoEntity s = throwStilettoAt(helper, owner, 3.5, 1.45, 6.0, new Vec3(1.5, 0, 0));
        HitCounter counter = new HitCounter(s);
        counter.register();
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(counter.hits.get() == 1,
                    "the stiletto must hurt its target exactly once, hurt attempts: " + counter.hits.get());
            helper.assertTrue(Math.abs((before - pig.getHealth()) - StilettoEntity.DAMAGE) < 1e-3,
                    "damage dealt was " + (before - pig.getHealth()) + ", expected " + StilettoEntity.DAMAGE);
            helper.assertTrue(s.isRemoved(), "the stiletto entity must be discarded after the hit");
            helper.assertTrue(itemEntitiesOf(helper, item(helper, "stiletto")) == 1,
                    "exactly one stiletto must be left for pickup, found " + itemEntitiesOf(helper, item(helper, "stiletto")));
        });
        helper.runAfterDelay(110, () -> {
            counter.unregister();
            helper.assertTrue(itemEntitiesOf(helper, item(helper, "stiletto")) == 1,
                    "still exactly one stiletto after the dust settles (no late duplicate)");
            helper.assertTrue(stilettosInWorld(helper).isEmpty(), "no stiletto entity may linger");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fireweapon", timeoutTicks = 260)
    public static void aStilettoThatMissesDespawnsAtItsLifetimeCapAndDropsOneItem(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer owner = newPlayer(helper, Element.NONE);
        // Floats in mid-air with no velocity and no gravity: nothing will ever hit it, only the cap can end it.
        StilettoEntity s = throwStilettoAt(helper, owner, 8.5, 3.5, 6.5, Vec3.ZERO);
        s.setNoGravity(true);
        helper.runAfterDelay(StilettoEntity.MAX_FLIGHT_TICKS - 20, () -> {
            helper.assertFalse(s.isRemoved(), "the stiletto must still be flying shortly before its cap");
            helper.assertTrue(itemEntitiesOf(helper, item(helper, "stiletto")) == 0, "nothing is dropped early");
        });
        helper.runAfterDelay(StilettoEntity.MAX_FLIGHT_TICKS + 20, () -> {
            helper.assertTrue(s.isRemoved(), "the stiletto must be discarded after MAX_FLIGHT_TICKS");
            helper.assertTrue(itemEntitiesOf(helper, item(helper, "stiletto")) == 1,
                    "the despawned knife returns exactly one item, found " + itemEntitiesOf(helper, item(helper, "stiletto")));
        });
        helper.runAfterDelay(StilettoEntity.MAX_FLIGHT_TICKS + 60, () -> {
            helper.assertTrue(itemEntitiesOf(helper, item(helper, "stiletto")) == 1, "no second drop later");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fireweapon", timeoutTicks = 100)
    public static void aCreativeThrownStilettoReturnsNothing(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer creative = newPlayer(helper, Element.NONE);
        creative.getAbilities().instabuild = true;
        // The real item: nothing consumed, entity flagged as not retrievable
        ItemStack stack = new ItemStack(item(helper, "stiletto"), 2);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 6.5));
        creative.moveTo(at.x, at.y, at.z, -90.0f, 0.0f);
        creative.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(helper.getLevel(), creative, InteractionHand.MAIN_HAND);
        helper.assertTrue(stack.getCount() == 2, "creative throwing must not consume the stack");
        List<StilettoEntity> thrown = stilettosInWorld(helper);
        helper.assertTrue(thrown.size() == 1 && !thrown.get(0).isRetrievable(),
                "a creative throw must spawn a non-retrievable stiletto, found " + thrown.size());
        thrown.get(0).discard();

        // And it behaves: hit a pig, no item comes back
        Pig pig = spawnPig(helper, 9.0, 6.0);
        StilettoEntity s = throwStilettoAt(helper, creative, 3.5, 1.45, 6.0, new Vec3(1.5, 0, 0));
        s.setRetrievable(false);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the stiletto must still hit");
            helper.assertTrue(s.isRemoved(), "and be discarded");
            helper.assertTrue(itemEntitiesOf(helper, item(helper, "stiletto")) == 0,
                    "a creative stiletto must not drop an item (that would duplicate it)");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "fireweapon")
    public static void aSurvivalThrowConsumesOneAndSpawnsOneRetrievableStiletto(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer player = newPlayer(helper, Element.NONE);
        ItemStack stack = new ItemStack(item(helper, "stiletto"), 4);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 6.5));
        player.moveTo(at.x, at.y, at.z, -90.0f, 0.0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(stack.getCount() == 3, "one stiletto must be consumed, " + stack.getCount() + " left");
        List<StilettoEntity> thrown = stilettosInWorld(helper);
        helper.assertTrue(thrown.size() == 1, "exactly one stiletto entity must be thrown, found " + thrown.size());
        helper.assertTrue(thrown.get(0).isRetrievable(), "a survival throw is retrievable");
        helper.assertTrue(thrown.get(0).getOwner() == player, "the thrower must be the owner");
        helper.assertTrue(thrown.get(0).getDeltaMovement().x > 1.0, "thrown along the look direction (+x), was "
                + thrown.get(0).getDeltaMovement());
        helper.assertTrue(player.getCooldowns().isOnCooldown(stack.getItem()), "throwing starts a short cooldown");
        thrown.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fireweapon", timeoutTicks = 100)
    public static void aStilettoHittingABlockNeverChangesBlocks(GameTestHelper helper) {
        buildFloor(helper);
        ServerPlayer owner = newPlayer(helper, Element.NONE);
        // A target block is powered by any projectile hit (BlockState#onProjectileHit): the stiletto
        // must not trigger it, and must not change the block in any other way.
        BlockPos targetPos = new BlockPos(9, 1, 6);
        helper.setBlock(targetPos, Blocks.TARGET);
        BlockPos coverPos = new BlockPos(9, 2, 6);
        helper.setBlock(coverPos, Blocks.DIRT);
        StilettoEntity s = throwStilettoAt(helper, owner, 3.5, 1.5, 6.5, new Vec3(1.5, 0, 0));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(s.isRemoved(), "the stiletto must stop at the block and be discarded");
            helper.assertBlockState(targetPos, st -> st.is(Blocks.TARGET) && st.getValue(BlockStateProperties.POWER) == 0,
                    () -> "the target block was triggered or changed by a stiletto");
            helper.assertBlock(coverPos, b -> b == Blocks.DIRT, "the neighbouring block must be untouched");
            int returned = itemEntitiesOf(helper, item(helper, "stiletto"));
            helper.assertTrue(returned == 1,
                    "the knife that hit a block returns exactly one item, found " + returned);
            helper.succeed();
        });
    }
}
