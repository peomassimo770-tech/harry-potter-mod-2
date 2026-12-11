package it.hpmod;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class WandItem extends Item {
    /** Impostato dal client: apre il libro degli incantesimi. */
    public static Runnable openMenu = () -> {};

    public WandItem(Settings settings) {
        super(settings);
    }

    public static String getSpellId(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt != null && nbt.contains("Spell")) {
            return nbt.getString("Spell");
        }
        return "lumos";
    }

    public static void setSpell(ItemStack stack, String id) {
        stack.getOrCreateNbt().putString("Spell", id);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        if (world.isClient()) {
            // Shift + click destro: apre il libro degli incantesimi
            if (player.isSneaking()) openMenu.run();
            return TypedActionResult.success(stack, true);
        }
        if (player.isSneaking()) {
            return TypedActionResult.success(stack, false);
        }
        if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) {
            return TypedActionResult.pass(stack);
        }

        String id = getSpellId(stack);
        Spells.Spell spell = Spells.get(id);
        if (spell == null) return TypedActionResult.fail(stack);
        if (!SpellData.get(sw.getServer()).has(sp.getUuid(), id)) {
            sp.sendMessage(Text.literal("Non hai ancora sbloccato " + spell.name()
                + ". Apri il libro con Shift + click destro"), true);
            return TypedActionResult.fail(stack);
        }
        spell.cast().run(sw, sp);
        sp.sendMessage(Text.literal(spell.name() + "!"), true);
        player.getItemCooldownManager().set(this, 15);
        return TypedActionResult.success(stack, false);
    }
}
