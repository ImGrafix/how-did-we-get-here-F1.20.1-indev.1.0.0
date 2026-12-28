package com.ancient;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import java.util.*;

public class PlayerData extends PersistentState {
    private final Map<UUID, Integer> chosen = new HashMap<>();

    private static PlayerData get(ServerPlayerEntity p) {
        return p.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(PlayerData::read, PlayerData::new, "ancient_players");
    }
    private static PlayerData read(NbtCompound nbt) {
        PlayerData d = new PlayerData();
        for (String key : nbt.getKeys()) d.chosen.put(UUID.fromString(key), nbt.getInt(key));
        return d;
    }
    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        chosen.forEach((id, v) -> nbt.putInt(id.toString(), v));
        return nbt;
    }
    public static boolean hasChosen(ServerPlayerEntity p) { return get(p).chosen.containsKey(p.getUuid()); }
    public static Difficulty difficulty(ServerPlayerEntity p) {
        return Difficulty.values()[get(p).chosen.getOrDefault(p.getUuid(), 0)];
    }
    public static void choose(ServerPlayerEntity p, int index) {
        PlayerData d = get(p);
        d.chosen.put(p.getUuid(), index);
        d.markDirty();
    }
}
