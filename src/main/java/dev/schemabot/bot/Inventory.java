package dev.schemabot.bot;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.List;

public class Inventory {
    private static final List<Item> SCAFFOLD = List.of(Items.DIRT, Items.COBBLESTONE, Items.NETHERRACK,
            Items.COBBLED_DEEPSLATE, Items.STONE);

    public static int find(MinecraftClient client, Item item) {
        for (int i = 0; i < 36; i++)
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        return -1;
    }

    public static Item scaffoldItem(MinecraftClient client) {
        for (Item item : SCAFFOLD)
            if (find(client, item) >= 0) return item;
        return null;
    }

    /** Bierze przedmiot do ręki. false = jeszcze trwa przenoszenie z plecaka. */
    public static boolean hold(MinecraftClient client, int slot) {
        if (slot < 9) {
            client.player.getInventory().selectedSlot = slot;
            return true;
        }
        client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId, slot, 8,
                SlotActionType.SWAP, client.player);
        client.player.getInventory().selectedSlot = 8;
        return false;
    }

    public static void holdBestTool(MinecraftClient client, BlockState state) {
        int best = client.player.getInventory().selectedSlot;
        float speed = client.player.getMainHandStack().getMiningSpeedMultiplier(state);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.getMiningSpeedMultiplier(state) > speed) {
                speed = stack.getMiningSpeedMultiplier(state);
                best = i;
            }
        }
        client.player.getInventory().selectedSlot = best;
    }
}
