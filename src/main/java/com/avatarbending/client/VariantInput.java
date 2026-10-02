package com.avatarbending.client;

import com.avatarbending.ability.AbilityVariant;
import net.minecraft.client.Minecraft;

/**
 * Reads which ability variant the player is asking for at the moment the bend key is released
 * (ruling R-INPUT): the {@link KeyBinds#MODIFIER} key selects the MODIFIER variant, vanilla sneak
 * selects SHIFT, MODIFIER wins if both are held. The precedence itself is the pure
 * {@link AbilityVariant#fromInput}; this class only samples the two keys. The id actually sent is
 * {@code Abilities.REGISTRY.resolve(equipped, VariantInput.current())}, which falls back to the
 * family root when the ability has no such variant.
 */
final class VariantInput {
    private VariantInput() {}

    static AbilityVariant current() {
        Minecraft mc = Minecraft.getInstance();
        return AbilityVariant.fromInput(KeyBinds.MODIFIER.isDown(), mc.options.keyShift.isDown());
    }
}
