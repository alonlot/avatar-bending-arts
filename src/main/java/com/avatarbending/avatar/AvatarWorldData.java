package com.avatarbending.avatar;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Who the world's living Avatar is (spec 3.1: one Avatar per world). Stored on the overworld. */
public final class AvatarWorldData extends SavedData {
    private static final String NAME = "avatarbending_avatar";
    @Nullable private UUID avatar;

    public static AvatarWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AvatarWorldData::load, AvatarWorldData::new, NAME);
    }

    private static AvatarWorldData load(CompoundTag tag) {
        AvatarWorldData d = new AvatarWorldData();
        if (tag.hasUUID("Avatar")) d.avatar = tag.getUUID("Avatar");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (avatar != null) tag.putUUID("Avatar", avatar);
        return tag;
    }

    @Nullable public UUID avatar() { return avatar; }

    public void setAvatar(@Nullable UUID uuid) {
        avatar = uuid;
        setDirty();
    }

    /** True when an Avatar other than {@code candidate} is on record. */
    public boolean anotherAvatar(UUID candidate) { return avatar != null && !avatar.equals(candidate); }
}
