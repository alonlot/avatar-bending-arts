package com.avatarbending.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.resources.ResourceLocation;

/**
 * The mod's element-neutral particle sprites (VFX engine upgrade), each a registered particle type
 * with its own sheet ({@code build_scripts/vfx/gen_particles.py}) and motion. Abilities name them
 * in a {@code VfxSpec.Emitter} by {@link #id()}; the ramp tints them, so one sheet serves every
 * element. Common code: no client types.
 *
 * <ul>
 *   <li>{@link #SMOKE} - cartoon puffs that rise, swell and thin out; lit by the world.</li>
 *   <li>{@link #EMBER} - tiny glowing flecks drifting up on the heat, flickering.</li>
 *   <li>{@link #SPARK} - bright streaks stretched along their velocity, falling and bouncing.</li>
 *   <li>{@link #FLASH} - a short starburst that pops and fades in a few ticks.</li>
 *   <li>{@link #SPRAY} - droplet clusters that fall (water).</li>
 *   <li>{@link #MIST} - soft drifting wisps (water, steam, air).</li>
 *   <li>{@link #DUST} - earthy puffs that settle (earth, air).</li>
 *   <li>{@link #DEBRIS} - tumbling rock chips under gravity (earth).</li>
 *   <li>{@link #WIND} - curved streaks along their velocity (air).</li>
 *   <li>{@link #BLOB} - one big solid flat-toned blob with a bright edge that falls and shrinks away (water splash).</li>
 * </ul>
 */
public enum VfxSprite {
    SMOKE("smoke", false, VfxRamp.SMOKE),
    EMBER("ember", true, VfxRamp.FIRE),
    SPARK("spark", true, VfxRamp.FIRE),
    FLASH("flash", true, VfxRamp.FIRE),
    SPRAY("spray", false, VfxRamp.WATER),
    MIST("mist", false, VfxRamp.VAPOR),
    DUST("dust", false, VfxRamp.SMOKE),
    DEBRIS("debris", false, VfxRamp.SMOKE),
    WIND("wind", true, VfxRamp.VAPOR),
    BLOB("blob", false, VfxRamp.WATER);

    private final String path;
    private final boolean emissive;
    private final VfxRamp defaultRamp;
    private final ResourceLocation id;

    VfxSprite(String path, boolean emissive, VfxRamp defaultRamp) {
        this.path = path;
        this.emissive = emissive;
        this.defaultRamp = defaultRamp;
        this.id = new ResourceLocation(AvatarBending.MODID, path);
    }

    /** The registered particle type id, e.g. {@code avatarbending:smoke}. */
    public ResourceLocation id() { return id; }

    public String path() { return path; }

    /** Whether it is its own light (drawn emissive and fed to the bloom) or lit by the world. */
    public boolean emissive() { return emissive; }

    /** The ramp a spec would normally pair with it (documentation and defaults only). */
    public VfxRamp defaultRamp() { return defaultRamp; }

    public static VfxSprite byId(ResourceLocation id) {
        if (id == null || !AvatarBending.MODID.equals(id.getNamespace())) return null;
        for (VfxSprite s : values()) if (s.path.equals(id.getPath())) return s;
        return null;
    }
}
