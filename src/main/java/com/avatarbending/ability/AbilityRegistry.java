package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Id to ability lookup, plus the family model (Plan 1D amendment 4): every ability belongs to a
 * family whose root is a {@link AbilityVariant#PRIMARY} ability; MODIFIER / SHIFT variants hang
 * off a root and are only reachable through {@link #resolve}. Pure logic: no Minecraft types.
 */
public class AbilityRegistry {
    private final Map<String, Ability> byId = new LinkedHashMap<>();
    /** family root id to (variant to the id occupying that slot). */
    private final Map<String, Map<AbilityVariant, String>> slots = new HashMap<>();

    /**
     * Registers an ability, failing fast on a malformed family: a primary's family must be its own
     * id; a variant's family must already be registered, be a primary, share the variant's
     * element, and the (family, variant) slot must be free.
     */
    public void register(Ability ability) {
        String id = ability.id();
        if (byId.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate ability id: " + id);
        }
        AbilityVariant variant = ability.variant();
        String family = ability.family();
        if (variant == AbilityVariant.PRIMARY) {
            if (!id.equals(family)) {
                throw new IllegalArgumentException("Primary ability " + id
                        + " must be its own family, but declares family " + family);
            }
        } else {
            if (id.equals(family)) {
                throw new IllegalArgumentException("Variant " + id + " (" + variant
                        + ") cannot be its own family root");
            }
            Ability root = byId.get(family);
            if (root == null) {
                throw new IllegalArgumentException("Variant " + id + " declares family " + family
                        + " which is not registered yet (register the primary first)");
            }
            if (root.variant() != AbilityVariant.PRIMARY) {
                throw new IllegalArgumentException("Variant " + id + " declares family " + family
                        + " which is itself a variant, not a family root");
            }
            if (root.element() != ability.element()) {
                throw new IllegalArgumentException("Variant " + id + " is " + ability.element()
                        + " but its family " + family + " is " + root.element());
            }
            String taken = slots.getOrDefault(family, Map.of()).get(variant);
            if (taken != null) {
                throw new IllegalStateException("Family " + family + " already has a " + variant
                        + " variant: " + taken + " (cannot also register " + id + ")");
            }
        }
        byId.put(id, ability);
        slots.computeIfAbsent(family, k -> new EnumMap<>(AbilityVariant.class))
                .put(variant, id);
    }

    public Optional<Ability> get(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    /**
     * Turns what a player types into a registry id: {@code fire_fists} and
     * {@code avatarbending:fire_fists} both become {@code avatarbending:fire_fists}. Registry ids
     * are namespaced, but Brigadier's unquoted strings cannot contain ':', so commands take the
     * bare name and this adds the namespace.
     */
    public static String normalizeId(String raw) {
        String id = raw.trim().toLowerCase(java.util.Locale.ROOT);
        return id.contains(":") ? id : "avatarbending:" + id;
    }

    /** The bare (namespace-free) id players type, for command suggestions. */
    public static String shortId(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    public List<Ability> forElement(Element element) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) if (a.element() == element) out.add(a);
        return out;
    }

    /**
     * Everything this bender has actually learned, in registration order. Family roots only: a
     * variant is never offered (so the wheel cannot equip one), even if a legacy save had one in
     * its learned set.
     */
    public List<Ability> available(BenderState state) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) {
            if (a.variant() == AbilityVariant.PRIMARY && a.element() == state.getElement()
                    && state.hasLearned(a.id())) out.add(a);
        }
        return out;
    }

    public List<Ability> all() { return new ArrayList<>(byId.values()); }

    /** Family roots (primaries) of an element, in registration order. */
    public List<Ability> familyRoots(Element element) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) {
            if (a.variant() == AbilityVariant.PRIMARY && a.element() == element) out.add(a);
        }
        return out;
    }

    /** The family root of a registered id (itself for a primary); empty for an unknown id. */
    public Optional<Ability> familyRoot(String id) {
        Ability a = byId.get(id);
        if (a == null) return Optional.empty();
        return Optional.ofNullable(byId.get(a.family()));
    }

    /**
     * The id a charge is stamped and measured under: the FAMILY ROOT of {@code abilityId}, or the
     * id itself when it is not registered. The begin stamps the ability the player is holding (the
     * root, from {@code KeyBinds}), but the id sent at release may be a MODIFIER / SHIFT variant
     * of it (R-INPUT), so the charge must be measured against the root or a variant cast would
     * silently lose the charge it was held for.
     */
    public String chargeId(String abilityId) {
        return familyRoot(abilityId).map(Ability::id).orElse(abilityId);
    }

    /**
     * The server-authoritative charge (0 to 1) of releasing {@code abilityId} at {@code nowTick}
     * given the stamped {@code start}: {@link ChargeClock#chargeAt} measured against
     * {@link #chargeId}. {@code CUseAbilityPacket.release} calls exactly this.
     */
    public float chargeAt(ChargeClock.Start start, String abilityId, int nowTick) {
        return ChargeClock.chargeAt(start, chargeId(abilityId), nowTick);
    }

    /** True only for a registered family root. Equip and the wheel accept nothing else. */
    public boolean isFamilyRoot(String id) {
        Ability a = byId.get(id);
        return a != null && a.variant() == AbilityVariant.PRIMARY;
    }

    /**
     * The registered id to send for {@code familyId} + {@code variant}. {@code familyId} may be
     * any member of the family; it is normalised to its root first. Falls back to the root when
     * the family has no variant of the requested kind (e.g. Fire Fists has no modifier variant).
     * An empty or unknown id is returned unchanged (the server refuses unknown ids; the client
     * guards empty before sending).
     */
    public String resolve(String familyId, AbilityVariant variant) {
        Ability a = byId.get(familyId);
        if (a == null) return familyId;
        String root = a.family();
        if (variant == AbilityVariant.PRIMARY) return root;
        String chosen = slots.getOrDefault(root, Map.of()).get(variant);
        return chosen != null ? chosen : root;
    }

    /** Result of {@link #learn}: the family root that was learned and the outcome. */
    public record FamilyLearn(Ability root, BenderState.LearnResult result) {}

    /**
     * Learning teaches the whole family: the given id is resolved to its family root and THAT is
     * learned, with the root's element and tier, so the learned set only ever contains roots.
     * Empty when the id is not registered.
     */
    public Optional<FamilyLearn> learn(BenderState state, String abilityId) {
        return familyRoot(abilityId).map(root ->
                new FamilyLearn(root, state.learn(root.id(), root.element(), root.requiredTier())));
    }
}
