package it.hpmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Set;

public class HarryPotterMod implements ModInitializer {
    public static final String MODID = "hpmod";
    public static final Item WAND = new WandItem(new Item.Settings().maxCount(1));

    public static final Identifier UNLOCK = new Identifier(MODID, "unlock");
    public static final Identifier SELECT = new Identifier(MODID, "select");
    public static final Identifier REQUEST = new Identifier(MODID, "request");
    public static final Identifier SYNC = new Identifier(MODID, "sync");

    /** Manda al giocatore i suoi livelli di XP e gli incantesimi sbloccati. */
    public static void sync(ServerPlayerEntity p) {
        Set<String> u = SpellData.get(p.getServer()).unlocked(p.getUuid());
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(p.experienceLevel);
        b.writeVarInt(u.size());
        for (String s : u) b.writeString(s);
        ServerPlayNetworking.send(p, SYNC, b);
    }

    @Override
    public void onInitialize() {
        Registry.register(Registries.ITEM, new Identifier(MODID, "wand"), WAND);
        Spells.init();
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.add(WAND));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));

        ServerPlayNetworking.registerGlobalReceiver(REQUEST,
            (server, player, handler, buf, responseSender) -> server.execute(() -> sync(player)));

        ServerPlayNetworking.registerGlobalReceiver(UNLOCK, (server, player, handler, buf, responseSender) -> {
            String id = buf.readString();
            server.execute(() -> {
                Spells.Spell s = Spells.get(id);
                if (s == null) return;
                SpellData d = SpellData.get(server);
                if (!d.has(player.getUuid(), id)) {
                    int c = Spells.cost(id);
                    if (player.experienceLevel < c) {
                        player.sendMessage(Text.literal("Ti servono " + c + " livelli di esperienza"), true);
                    } else {
                        player.addExperienceLevels(-c);
                        d.add(player.getUuid(), id);
                        player.sendMessage(Text.literal("Hai sbloccato " + s.name() + "!"), true);
                    }
                }
                sync(player);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(SELECT, (server, player, handler, buf, responseSender) -> {
            String id = buf.readString();
            server.execute(() -> {
                ItemStack wand = player.getMainHandStack().getItem() instanceof WandItem
                    ? player.getMainHandStack()
                    : player.getOffHandStack();
                if (!(wand.getItem() instanceof WandItem)) {
                    player.sendMessage(Text.literal("Tieni la bacchetta in mano"), true);
                    return;
                }
                Spells.Spell s = Spells.get(id);
                if (s != null && SpellData.get(server).has(player.getUuid(), id)) {
                    WandItem.setSpell(wand, id);
                    player.sendMessage(Text.literal("Incantesimo: " + s.name()), true);
                }
            });
        });
    }
}
