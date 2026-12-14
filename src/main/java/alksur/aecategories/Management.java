// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.*;

public class Management extends AbstractContainerMenu {
    static final int PAGE = 5;
    final Terminal host;
    long revision;
    int offset, count;
    boolean multiple, dirty = true;
    List<Terminal.Entry> page = List.of();

    Management(int id, Inventory inv, Terminal host) {
        super(Categories.MENU.get(), id);
        this.host = host;
        for (int i = 0; i < 36; i++)
            addSlot(
                    new Slot(
                            inv,
                            (i + 9) % 36,
                            42 + i % 9 * 18,
                            137 + i / 9 * 18 + (i >= 27 ? 4 : 0)));
    }

    @Override
    public boolean stillValid(Player p) {
        return host == null
                || p.mayBuild()
                        && !p.isSpectator()
                        && !host.isRemoved()
                        && p.level() == host.getLevel()
                        && p.canInteractWithBlock(host.getBlockPos(), 4);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int slot) {
        if (host != null && stillValid(p) && slot >= 0 && slot < 36) {
            var s = slots.get(slot).getItem();
            if (Rule.card(s)) {
                String name = s.getHoverName().getString();
                if (s.getItem() instanceof Card && !Rule.read(s).name().isBlank())
                    name = Rule.read(s).name();
                host.cards.add(
                        new Terminal.Entry(
                                UUID.randomUUID(),
                                name.substring(0, Math.min(32, name.length())),
                                s.split(1)));
                slots.get(slot).setChanged();
                offset = Math.max(0, host.cards.size() - PAGE);
                host.changed();
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (host == null || (!dirty && revision == host.revision)) return;
        revision = host.revision;
        dirty = false;
        count = host.cards.size();
        offset = Math.clamp(offset, 0, Math.max(0, count - PAGE));
        var player = (ServerPlayer) ((Inventory) slots.getFirst().container).player;
        Sync.send(
                player,
                containerId,
                revision,
                offset,
                count,
                host.multiple,
                host.cards.subList(offset, Math.min(count, offset + PAGE)));
    }

    record Action(int menu, long revision, int index, int action, String name)
            implements CustomPacketPayload {
        static final Type<Action> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(Categories.ID, "manage"));
        static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC =
                StreamCodec.of(
                        (b, m) -> {
                            b.writeInt(m.menu);
                            b.writeLong(m.revision);
                            b.writeInt(m.index);
                            b.writeByte(m.action);
                            b.writeUtf(m.name, 32);
                        },
                        b ->
                                new Action(
                                        b.readInt(),
                                        b.readLong(),
                                        b.readInt(),
                                        b.readByte(),
                                        b.readUtf(32)));

        @Override
        public Type<Action> type() {
            return TYPE;
        }

        static void handle(Action a, IPayloadContext ctx) {
            var p = ctx.player();
            if (!(p.containerMenu instanceof Management m)
                    || m.containerId != a.menu
                    || !m.stillValid(p)
                    || m.host.revision != a.revision) return;
            var t = m.host;
            var list = t.cards;
            int i = a.index;
            if (a.action == 0) {
                m.offset = i;
                m.dirty = true;
                return;
            }
            if (a.action == 1) t.multiple = !t.multiple;
            else {
                if (i < 0 || i >= list.size()) return;
                var entry = list.get(i);
                switch (a.action) {
                    case 2, 3 -> {
                        int to = i + (a.action == 2 ? -1 : 1);
                        if (to < 0 || to >= list.size()) return;
                        Collections.swap(list, i, to);
                        m.offset = Math.clamp(m.offset, to - PAGE + 1, to);
                    }
                    case 4 -> p.getInventory().placeItemBackInInventory(list.remove(i).stack());
                    case 5 -> {
                        var name = StringUtil.filterText(a.name).strip();
                        if (name.isEmpty()) return;
                        list.set(i, new Terminal.Entry(entry.id(), name, entry.stack()));
                    }
                    default -> {
                        return;
                    }
                }
            }
            t.changed();
        }
    }
}
