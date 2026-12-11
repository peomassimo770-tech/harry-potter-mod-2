package it.hpmod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

import java.util.List;

/** Pagina a parte (non l'inventario) con tutti gli incantesimi. */
public class SpellScreen extends Screen {
    private static final int PER_PAGE = 10;
    private int page = 0;

    public SpellScreen() {
        super(Text.literal("Libro degli incantesimi"));
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            ItemStack main = mc.player.getMainHandStack();
            if (main.getItem() instanceof WandItem) ClientData.selected = WandItem.getSpellId(main);
        }
    }

    public void refresh() {
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        List<Spells.Spell> all = Spells.all();
        int pages = (all.size() - 1) / PER_PAGE + 1;
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;

        int left = width / 2 - 155;
        int right = width / 2 + 5;
        int top = 50;

        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= all.size()) break;
            Spells.Spell s = all.get(idx);
            boolean unlocked = Spells.cost(s.id()) == 0 || ClientData.unlocked.contains(s.id());
            int x = (i % 2 == 0) ? left : right;
            int y = top + (i / 2) * 26;
            String label;
            if (unlocked) {
                label = (s.id().equals(ClientData.selected) ? "> " : "") + s.name() + " [usa]";
            } else {
                label = s.name() + " - " + Spells.cost(s.id()) + " liv.";
            }
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> press(s, unlocked))
                .dimensions(x, y, 150, 20).build());
        }

        ButtonWidget prev = ButtonWidget.builder(Text.literal("< Indietro"), b -> {
            page--;
            refresh();
        }).dimensions(left, height - 30, 70, 20).build();
        prev.active = page > 0;
        addDrawableChild(prev);

        addDrawableChild(ButtonWidget.builder(Text.literal("Chiudi"), b -> close())
            .dimensions(width / 2 - 40, height - 30, 80, 20).build());

        ButtonWidget next = ButtonWidget.builder(Text.literal("Avanti >"), b -> {
            page++;
            refresh();
        }).dimensions(right + 80, height - 30, 70, 20).build();
        next.active = page < pages - 1;
        addDrawableChild(next);
    }

    private void press(Spells.Spell s, boolean unlocked) {
        PacketByteBuf b = PacketByteBufs.create();
        b.writeString(s.id());
        if (unlocked) {
            ClientData.selected = s.id();
            ClientPlayNetworking.send(HarryPotterMod.SELECT, b);
        } else {
            ClientPlayNetworking.send(HarryPotterMod.UNLOCK, b);
        }
        refresh();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
            Text.literal("Livelli di esperienza: " + ClientData.level), width / 2, 28, 0x55FF55);
        super.render(ctx, mouseX, mouseY, delta);
    }
}
