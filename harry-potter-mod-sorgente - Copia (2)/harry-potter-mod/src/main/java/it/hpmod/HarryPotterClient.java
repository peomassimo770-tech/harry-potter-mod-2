package it.hpmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class HarryPotterClient implements ClientModInitializer {
    public static KeyBinding MENU_KEY;

    @Override
    public void onInitializeClient() {
        MENU_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.hpmod.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.hpmod"));

        WandItem.openMenu = HarryPotterClient::openMenu;

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (MENU_KEY.wasPressed()) openMenu();
        });

        ClientPlayNetworking.registerGlobalReceiver(HarryPotterMod.SYNC, (client, handler, buf, sender) -> {
            int level = buf.readVarInt();
            int n = buf.readVarInt();
            Set<String> unlocked = new HashSet<>();
            for (int i = 0; i < n; i++) unlocked.add(buf.readString());
            client.execute(() -> {
                ClientData.level = level;
                ClientData.unlocked = unlocked;
                if (client.currentScreen instanceof SpellScreen sc) sc.refresh();
            });
        });
    }

    public static void openMenu() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        ClientPlayNetworking.send(HarryPotterMod.REQUEST, PacketByteBufs.create());
        mc.setScreen(new SpellScreen());
    }
}
