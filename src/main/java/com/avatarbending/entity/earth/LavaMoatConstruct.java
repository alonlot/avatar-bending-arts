package com.avatarbending.entity.earth;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.earth.LavabendingRules;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthWorldEdit;
import com.avatarbending.world.earth.LavabendingBlocks;
import com.avatarbending.world.earth.LavabendingVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The lava moat (earth spec #14): one entity that owns the ring of cells melted round the caster.
 * The cells are dug one block deep in a ripple over {@link LavabendingRules#MOAT_RIPPLE_TICKS} ticks
 * (journalled edits through {@link EarthEditSession}); a creature (not the caster) standing in a
 * melted cell is slowed and, every {@link LavabendingRules#MOAT_DAMAGE_INTERVAL} ticks, burned.
 * When it expires, or when Cool to Stone turns it, the cells it dug become {@code minecraft:stone}
 * through the journal, so a TEMPORARY world-edit mode still restores the originals. With
 * {@code lavabending.writesRealLava} the dug cells hold lava source blocks meanwhile; lava never
 * remains once the moat is over.
 */
public class LavaMoatConstruct extends BendingConstruct implements LavaConstruct {
    private static final int CAP = 128;

    /** Cells still to melt, in ripple order. */
    private final List<BlockPos> pending = new ArrayList<>();
    /** Cells that burn and slow (dug ones, and ones the world refused to change in constructs-only mode). */
    private final List<BlockPos> cells = new ArrayList<>();
    /** Cells whose block this moat really dug: they end as stone. */
    private final List<BlockPos> dug = new ArrayList<>();
    private int next;
    private int age;
    private boolean realLava;
    private boolean settled;
    private String abilityPath = LavabendingRules.MOAT_ID;
    /** Held looks: the whole-moat ambience, then the molten pools in chunks of {@link LavabendingVfx#POOL_CHUNK} cells. */
    private VfxHandle ambient;
    private final List<VfxHandle> pools = new ArrayList<>();
    /** Cells drawn so far, and the crust front the pools were last drawn with. */
    private int drawnCells;
    private int drawnCrust = -1;

    public LavaMoatConstruct(EntityType<? extends LavaMoatConstruct> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Starts a moat that will melt {@code ring} (ripple order) round {@code centre}. */
    public static LavaMoatConstruct melt(ServerLevel level, EntityType<LavaMoatConstruct> type, ServerPlayer owner,
                                         String abilityId, Vec3 centre, List<BlockPos> ring) {
        int life = EarthConfig.moatLifeTicks(LavabendingRules.MOAT_LIFE_TICKS);
        return BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId), centre, life, c -> {
            for (BlockPos p : ring) c.pending.add(p.immutable());
            c.realLava = EarthConfig.writesRealLava();
            c.abilityPath = abilityId;
        });
    }

    /** Keeps this moat alive for at least {@code ticks} more ticks (the recorder's staging: a moat to cool). */
    public void extendLife(int ticks) {
        this.life = Math.max(this.life, ticks);
    }

    /** The cells that burn and slow, as melted so far. */
    public List<BlockPos> cells() { return List.copyOf(cells); }

    /** The cells whose ground this moat dug (they end as stone). */
    public List<BlockPos> dugCells() { return List.copyOf(dug); }

    // ---------------------------------------------------------------- tick

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        if (next < pending.size()) meltRipple(level);
        if (!cells.isEmpty()) hurtWaders(level);
        look(level);
        if (age % 50 == 25) EarthSoundCues.play(level, position(), "lavabending", "loop", 0.5f, 0.9f);
        age++;
    }

    private void meltRipple(ServerLevel level) {
        if (age == 0) {
            EarthSoundCues.play(level, position(), "lavabending", "release", 0.9f, 0.9f);
            LavabendingVfx.moatStrike(level, position());
        }
        ServerPlayer owner = owner();
        if (owner == null) { next = pending.size(); return; } // nobody to dig for
        List<BlockPos> melted = new ArrayList<>();
        try (EarthEditSession s = EarthWorldEdit.begin(level, owner, abilityPath, CAP)) {
            while (next < pending.size() && LavabendingRules.rippleTick(next, pending.size()) <= age) {
                BlockPos cell = pending.get(next++);
                EarthEditSession.Take take = s.take(cell, Direction.UP);
                if (!take.construct()) continue;
                cells.add(cell);
                if (!take.phantom()) {
                    dug.add(cell);
                    if (realLava) s.place(cell, Blocks.LAVA.defaultBlockState(), Direction.UP);
                }
                melted.add(cell);
            }
        }
        if (!melted.isEmpty()) LavabendingVfx.moatMelt(level, melted);
    }

    /**
     * Keeps the held looks in step: pools for the cells melted so far (as many chunks as needed), the
     * ambience over the ring, and, in the last {@link LavabendingVfx#MOAT_COOLING_TICKS} ticks, a crust
     * that spreads round the ring in ripple order with steam rising off it.
     */
    private void look(ServerLevel level) {
        if (cells.isEmpty()) return;
        float cooling = life >= LavabendingVfx.MOAT_COOLING_TICKS ? 0f
                : 1f - life / (float) LavabendingVfx.MOAT_COOLING_TICKS;
        int crustFront = Math.round(cooling * cells.size());
        boolean changed = cells.size() != drawnCells || (crustFront != drawnCrust && age % 5 == 0);
        if (ambient == null) ambient = vfx().startAnchored(LavabendingVfx.moatAmbient(0f));
        if (!changed) {
            if (age % 100 == 99) renew(cooling, crustFront); // the held looks live on a 10 s lease
            return;
        }
        if (cooling > 0f && age % 5 == 0) ambient.update(LavabendingVfx.moatAmbient(cooling));
        draw(crustFront);
        drawnCells = cells.size();
        drawnCrust = crustFront;
    }

    private void renew(float cooling, int crustFront) {
        ambient.update(LavabendingVfx.moatAmbient(cooling));
        draw(crustFront);
    }

    private void draw(int crustFront) {
        int chunks = (cells.size() + LavabendingVfx.POOL_CHUNK - 1) / LavabendingVfx.POOL_CHUNK;
        for (int c = 0; c < chunks; c++) {
            var spec = LavabendingVfx.moatPools(position(), cells, c * LavabendingVfx.POOL_CHUNK, crustFront);
            if (c < pools.size()) pools.get(c).update(spec);
            else pools.add(vfx().startAnchored(spec));
        }
    }

    private void stopLooks() {
        if (ambient != null) ambient.stop();
        for (VfxHandle h : pools) h.stop();
        ambient = null;
        pools.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        stopLooks();
        super.remove(reason);
    }

    private AABB wadeBox() {
        double r = LavabendingRules.RING_OUTER + 1.5;
        return new AABB(getX() - r, getY() - 3, getZ() - r, getX() + r, getY() + 3, getZ() + r);
    }

    private boolean inACell(LivingEntity e) {
        for (BlockPos c : cells) {
            if (LavabendingRules.feetInCell(e.getX(), e.getY(), e.getZ(), c.getX(), c.getY(), c.getZ())) return true;
        }
        return false;
    }

    private void hurtWaders(ServerLevel level) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, wadeBox(),
                x -> x.isAlive() && !x.isSpectator() && !isOwner(x))) {
            if (!inACell(e)) continue;
            if (age % 4 == 0 || !e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LavabendingRules.MOAT_SLOW_TICKS,
                        LavabendingRules.MOAT_SLOW_AMPLIFIER, false, true, true));
            }
            if (age % LavabendingRules.MOAT_DAMAGE_INTERVAL == 0
                    && e.hurt(EarthDamage.source(level, this, owner()), LavabendingRules.MOAT_DAMAGE)) {
                e.setSecondsOnFire(LavabendingRules.MOAT_FIRE_SECONDS);
            }
        }
    }

    // ---------------------------------------------------------------- ending

    @Override
    protected void onExpire() {
        settle(null);
    }

    @Override
    public void coolNow(ServerPlayer cooler) {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, wadeBox(),
                    x -> x.isAlive() && !x.isSpectator() && x != cooler)) {
                if (inACell(e)) EarthBindings.bind(e, EarthBindings.Kind.ROCK_CUFFS, LavabendingRules.COOL_LOCK_TICKS, cooler);
            }
        }
        settle(cooler);
        discard();
    }

    /** Turns the cells this moat dug to stone (once), and sweeps lava the real-lava mode may have spread. */
    private void settle(@Nullable ServerPlayer cooler) {
        if (settled || !(level() instanceof ServerLevel level)) return;
        settled = true;
        BlockState stone = Blocks.STONE.defaultBlockState();
        ServerPlayer actor = owner() != null ? owner() : cooler;
        if (actor == null) {
            for (BlockPos c : dug) EarthWorldEdit.restoreUnowned(level, c, stone);
        } else {
            try (EarthEditSession s = EarthWorldEdit.begin(level, actor, abilityPath, CAP * 2)) {
                for (BlockPos c : dug) s.place(c, stone, Direction.UP);
                if (realLava) sweepLava(level, s);
            }
        }
        stopLooks();
        if (!dug.isEmpty()) LavabendingVfx.moatCooling(level, position(), dug, actor != null ? actor.getUUID() : null);
        if (!dug.isEmpty()) EarthSoundCues.play(level, position(), "lavabending", "cool", 0.9f, 1.0f);
    }

    /** Lava that ran out of a cell (real-lava mode) is cooled too: lava never remains. */
    private void sweepLava(ServerLevel level, EarthEditSession s) {
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos c : dug) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos p = c.offset(dx, dy, dz);
                        if (!seen.add(p)) continue;
                        BlockState st = level.getBlockState(p);
                        if (!LavabendingBlocks.isLava(st)) continue;
                        s.place(p, LavabendingRules.coolsToStone(st.getFluidState().isSource())
                                ? Blocks.STONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState(), Direction.UP);
                    }
                }
            }
        }
    }

    @Override
    public double distanceTo(Vec3 point) {
        double best = position().distanceTo(point) - LavabendingRules.RING_OUTER;
        if (cells.isEmpty()) return Math.max(0, best);
        best = Double.MAX_VALUE;
        for (BlockPos c : cells) best = Math.min(best, Vec3.atCenterOf(c).distanceTo(point));
        return best;
    }

    // ---------------------------------------------------------------- save

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Dug", new LongArrayTag(dug.stream().mapToLong(BlockPos::asLong).toArray()));
        tag.put("Cells", new LongArrayTag(cells.stream().mapToLong(BlockPos::asLong).toArray()));
        tag.putInt("Age", age);
        tag.putBoolean("RealLava", realLava);
        tag.putString("AbilityPath", abilityPath);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        dug.clear();
        cells.clear();
        pending.clear();
        for (long l : tag.getLongArray("Dug")) dug.add(BlockPos.of(l));
        for (long l : tag.getLongArray("Cells")) cells.add(BlockPos.of(l));
        age = Math.max(0, tag.getInt("Age"));
        realLava = tag.getBoolean("RealLava");
        if (tag.contains("AbilityPath", Tag.TAG_STRING)) abilityPath = tag.getString("AbilityPath");
        next = 0; // the ripple that was cut short by a reload is simply over
    }
}
