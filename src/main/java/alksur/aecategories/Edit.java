// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;

record Edit(InteractionHand hand, boolean attribute, Rule rule) implements CustomPacketPayload {
    static final Type<Edit> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Categories.ID, "edit"));
    static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC =
            StreamCodec.of(
                    (buf, msg) -> {
                        buf.writeEnum(msg.hand).writeBoolean(msg.attribute);
                        buf.writeUtf(msg.rule.name(), 20);
                        buf.writeByte(msg.rule.mode());
                        buf.writeBoolean(msg.rule.exact());
                        buf.writeByte(msg.rule.entries().size());
                        for (var entry : msg.rule.entries()) buf.writeUtf(entry, Rule.BYTES);
                    },
                    buf -> {
                        var hand = buf.readEnum(InteractionHand.class);
                        boolean attribute = buf.readBoolean();
                        String name = buf.readUtf(20);
                        int mode = buf.readUnsignedByte();
                        boolean exact = buf.readBoolean();
                        int count = buf.readUnsignedByte();
                        if (count > Rule.MAX) throw new IllegalArgumentException("Too many rules");
                        var entries = new ArrayList<String>();
                        int remaining = Rule.BYTES;
                        for (int i = 0; i < count; i++) {
                            String entry = buf.readUtf(remaining);
                            remaining -= entry.length();
                            entries.add(entry);
                        }
                        return new Edit(hand, attribute, new Rule(name, mode, entries, exact));
                    });

    @Override
    public Type<Edit> type() {
        return TYPE;
    }

    static void handle(Edit msg, IPayloadContext ctx) {
        var p = ctx.player();
        var stack = p.getItemInHand(msg.hand);
        var r = msg.rule;
        if (!(p.containerMenu instanceof FilterMenu menu)
                || menu.hand != msg.hand
                || !menu.stillValid(p)
                || !stack.is(msg.attribute ? Categories.ATTRIBUTE.get() : Categories.LIST.get()))
            return;
        if (r.mode() < 0
                || r.mode() > (msg.attribute ? 2 : 1)
                || r.name().isBlank()
                || !StringUtil.filterText(r.name()).equals(r.name())) return;
        if (r.fits() && r.entries().stream().allMatch(s -> Rule.valid(s, msg.attribute))) {
            var candidate = stack.copy();
            r.write(candidate);
            if (FilterBudget.stored(candidate, p.registryAccess()) < 0
                    || !FilterBudget.sendable(candidate, p.registryAccess())) {
                p.displayClientMessage(Categories.tr("card_limit"), true);
                return;
            }
            r.write(stack);
            p.inventoryMenu.broadcastChanges();
        }
    }
}
