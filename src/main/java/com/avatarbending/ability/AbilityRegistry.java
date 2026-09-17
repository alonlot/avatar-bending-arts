package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Id to ability lookup. Pure logic: no Minecraft types. */
public class AbilityRegistry {
    private final Map<String, Ability> byId = new LinkedHashMap<>();

    public void register(Ability ability) {
        if (byId.putIfAbsent(ability.id(), ability) != null) {
            throw new IllegalArgumentException("Duplicate ability id: " + ability.id());
        }
    }

    public Optional<Ability> get(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<Ability> forElement(Element element) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) if (a.element() == element) out.add(a);
        return out;
    }

    /** Everything this bender has actually learned, in registration order. */
    public List<Ability> available(BenderState state) {
        List<Ability> out = new ArrayList<>();
        for (Ability a : byId.values()) {
            if (a.element() == state.getElement() && state.hasLearned(a.id())) out.add(a);
        }
        return out;
    }

    public List<Ability> all() { return new ArrayList<>(byId.values()); }

    public void clear() { byId.clear(); }
}
