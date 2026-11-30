package com.avatarbending.avatar;

import com.avatarbending.registry.AvatarItems;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.npc.NpcBarks;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcRank;
import com.avatarbending.npc.NpcRole;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Avatar path at NPCs (spec 3.1): a Sage recognises the Avatar from the relic; a named master
 * of the next element in the cycle opens it; a named master of an opened element promotes the
 * Avatar once the current tier's families are all learned.
 */
public final class AvatarInteractions {
    private AvatarInteractions() {}

    /** Registered with {@code NpcInteractions}; returns true when it consumed the click. */
    public static boolean handle(NpcBenderEntity npc, Player player) {
        if (!(player instanceof ServerPlayer sp)) return false;
        BenderState s = BenderData.of(sp).map(BenderData::state).orElse(null);
        if (s == null) return false;
        if (npc.getRole() == NpcRole.SAGE && sp.getMainHandItem().is(AvatarItems.AVATAR_RELIC.get())) {
            recognise(npc, sp, s);
            return true;
        }
        if (npc.getRank() == NpcRank.NAMED_MASTER && s.avatar().isAvatar()) {
            Element e = npc.nation().element();
            if (!s.bends(e)) return open(npc, sp, s, e);
            if (e != s.getElement()) return promote(npc, sp, s, e);
        }
        return false;
    }

    static void recognise(NpcBenderEntity npc, ServerPlayer player, BenderState s) {
        AvatarWorldData data = AvatarWorldData.get(player.server);
        boolean another = data.anotherAvatar(player.getUUID());
        AvatarRules.Recognition r = AvatarRules.recognise(s, another);
        if (r != AvatarRules.Recognition.OK) {
            npc.bark(NpcBarks.Situation.REFUSE, 1f);
            player.displayClientMessage(Component.translatable("message.avatarbending.avatar.recognition."
                    + r.name().toLowerCase(Locale.ROOT)), false);
            return;
        }
        s.avatar().setAvatar(true);
        data.setAvatar(player.getUUID());
        player.getMainHandItem().shrink(1);
        npc.bark(NpcBarks.Situation.TEACH, 1f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 0.8f);
        player.server.getPlayerList().broadcastSystemMessage(
                Component.translatable("message.avatarbending.avatar.proclaimed", player.getDisplayName()), false);
        if (player.connection != null) BenderCapability.sync(player);
    }

    static boolean open(NpcBenderEntity npc, ServerPlayer player, BenderState s, Element e) {
        AvatarRules.Opening r = AvatarRules.canOpen(s, e);
        if (r != AvatarRules.Opening.OK) {
            npc.bark(NpcBarks.Situation.REFUSE, 1f);
            player.displayClientMessage(Component.translatable("message.avatarbending.avatar.open."
                    + r.name().toLowerCase(Locale.ROOT), Component.translatable("element.avatarbending." + e.getSerializedName())), false);
            return true;
        }
        s.avatar().openElement(e);
        // The master's first lesson: one novice family the master knows, if this build has any.
        for (Ability root : Abilities.REGISTRY.familyRoots(e)) {
            if (root.requiredTier() == MasteryTier.NOVICE && npc.state().hasLearned(root.id())) {
                s.learn(root.id(), e, MasteryTier.NOVICE);
                break;
            }
        }
        npc.bark(NpcBarks.Situation.TEACH, 1f);
        player.displayClientMessage(Component.translatable("message.avatarbending.avatar.opened",
                Component.translatable("element.avatarbending." + e.getSerializedName())), false);
        if (player.connection != null) BenderCapability.sync(player);
        return true;
    }

    static boolean promote(NpcBenderEntity npc, ServerPlayer player, BenderState s, Element e) {
        MasteryTier current = s.tierFor(e);
        List<String> roots = new ArrayList<>();
        for (Ability a : Abilities.REGISTRY.familyRoots(e)) if (a.requiredTier() == current) roots.add(a.id());
        MasteryTier next = AvatarRules.promotion(s, e, roots);
        if (next == null) return false; // fall through to ordinary teaching
        s.avatar().setExtraTier(e, next);
        npc.bark(NpcBarks.Situation.TEACH, 1f);
        player.displayClientMessage(Component.translatable("message.avatarbending.avatar.promoted",
                Component.translatable("element.avatarbending." + e.getSerializedName()),
                Component.translatable("tier.avatarbending." + next.getSerializedName())), false);
        if (player.connection != null) BenderCapability.sync(player);
        return true;
    }
}
