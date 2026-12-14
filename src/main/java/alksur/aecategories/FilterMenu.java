// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Samples are display-only. Keep the actual filter in its original hand. */
public final class FilterMenu extends AbstractContainerMenu {
    final InteractionHand hand;
    final ItemStack filter;

    FilterMenu(int id, Inventory inv, InteractionHand hand) {
        super(Categories.EDITOR.get(), id);
        this.hand = hand;
        this.filter = inv.player.getItemInHand(hand);
    }

    @Override
    public boolean stillValid(Player player) {
        return !player.isSpectator()
                && player.getItemInHand(hand) == filter
                && filter.getItem() instanceof Card;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
