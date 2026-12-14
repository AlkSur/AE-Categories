// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.List;

public class Card extends Item {
    public Card() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!level.isClientSide && !player.isSpectator())
            player.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) -> new FilterMenu(id, inv, hand), getDescription()),
                    buf -> buf.writeEnum(hand));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var rule = Rule.read(stack);
        if (!rule.entries().isEmpty()) {
            lines.add(
                    Component.literal(rule.name() + " · " + rule.entries().size())
                            .withColor(0x68dcd1));
            lines.add(Categories.tr("mode" + rule.mode()));
        }
        lines.add(Categories.tr("help").copy().withColor(0xaaaaaa));
    }
}
