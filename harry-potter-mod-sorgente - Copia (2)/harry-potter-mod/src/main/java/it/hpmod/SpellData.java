package it.hpmod;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Incantesimi sbloccati da ogni giocatore, salvati nel mondo. */
public class SpellData extends PersistentState {
    private final Map<UUID, Set<String>> map = new HashMap<>();

    public static SpellData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
            .getOrCreate(SpellData::load, SpellData::new, "hpmod_spells");
    }

    public static SpellData load(NbtCompound nbt) {
        SpellData d = new SpellData();
        for (String k : nbt.getKeys()) {
            NbtList l = nbt.getList(k, NbtElement.STRING_TYPE);
            Set<String> s = new LinkedHashSet<>();
            for (int i = 0; i < l.size(); i++) s.add(l.getString(i));
            d.map.put(UUID.fromString(k), s);
        }
        return d;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        map.forEach((u, s) -> {
            NbtList l = new NbtList();
            for (String x : s) l.add(NbtString.of(x));
            nbt.put(u.toString(), l);
        });
        return nbt;
    }

    public boolean has(UUID u, String id) {
        return Spells.cost(id) == 0 || map.getOrDefault(u, Set.of()).contains(id);
    }

    public void add(UUID u, String id) {
        map.computeIfAbsent(u, k -> new LinkedHashSet<>()).add(id);
        markDirty();
    }

    public Set<String> unlocked(UUID u) {
        Set<String> r = new LinkedHashSet<>();
        for (Spells.Spell s : Spells.all()) {
            if (has(u, s.id())) r.add(s.id());
        }
        return r;
    }
}
