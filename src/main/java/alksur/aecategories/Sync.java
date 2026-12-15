// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import appeng.menu.me.common.MEStorageMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

// Send complete generations in small batches. No partial generation becomes visible.
record Sync(
        int menu,
        long revision,
        int offset,
        int total,
        boolean multiple,
        boolean first,
        boolean last,
        List<Terminal.Entry> entries)
        implements CustomPacketPayload {
    static final Type<Sync> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Categories.ID, "sync"));
    static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC =
            StreamCodec.of(
                    (b, m) -> {
                        b.writeInt(m.menu);
                        b.writeLong(m.revision);
                        b.writeInt(m.offset);
                        b.writeInt(m.total);
                        b.writeBoolean(m.multiple);
                        b.writeBoolean(m.first);
                        b.writeBoolean(m.last);
                        b.writeVarInt(m.entries.size());
                        for (var e : m.entries()) {
                            b.writeUUID(e.id());
                            b.writeUtf(e.name().substring(0, Math.min(32, e.name().length())), 32);
                            ItemStack.STREAM_CODEC.encode(b, e.stack());
                        }
                    },
                    b -> {
                        int menu = b.readInt();
                        long rev = b.readLong();
                        int offset = b.readInt(), total = b.readInt();
                        boolean multi = b.readBoolean(),
                                first = b.readBoolean(),
                                last = b.readBoolean();
                        var entries = new ArrayList<Terminal.Entry>();
                        int size = b.readVarInt();
                        if (size < 0 || size > FilterBudget.BATCH)
                            throw new IllegalArgumentException("Invalid category batch");
                        for (int n = size; n > 0; n--)
                            entries.add(
                                    new Terminal.Entry(
                                            b.readUUID(),
                                            b.readUtf(32),
                                            ItemStack.STREAM_CODEC.decode(b)));
                        return new Sync(menu, rev, offset, total, multi, first, last, entries);
                    });

    @Override
    public Type<Sync> type() {
        return TYPE;
    }

    static void send(
            ServerPlayer player,
            int menu,
            long revision,
            int offset,
            int count,
            boolean multiple,
            List<Terminal.Entry> entries) {
        // Older worlds can contain oversized cards. Keep their slots and original server data.
        boolean warned = false;
        int i = 0;
        do {
            int end = Math.min(entries.size(), i + FilterBudget.BATCH);
            var batch = new ArrayList<Terminal.Entry>(end - i);
            for (var entry : entries.subList(i, end)) {
                if (FilterBudget.stored(entry.stack(), player.registryAccess()) > 0
                        && FilterBudget.sendable(entry.stack(), player.registryAccess())) {
                    batch.add(entry);
                } else {
                    if (!warned) player.displayClientMessage(Categories.tr("legacy_limit"), true);
                    warned = true;
                    batch.add(new Terminal.Entry(entry.id(), entry.name(),
                            new ItemStack(net.minecraft.world.item.Items.BARRIER)));
                }
            }
            PacketDistributor.sendToPlayer(
                    player,
                    new Sync(
                            menu,
                            revision,
                            offset,
                            count,
                            multiple,
                            i == 0,
                            end == entries.size(),
                            List.copyOf(batch)));
            i = end;
        } while (i < entries.size());
    }

    /** Controller revisions that were sent to a terminal. */
    private record State(long[] revisions) {}

    private static final Map<MEStorageMenu, State> sent = new WeakHashMap<>();

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (!(p.containerMenu instanceof MEStorageMenu m)) return;
        // Every ME storage menu shows the standard storage item list, so categories apply to
        // ME terminals, crafting terminals, pattern encoding terminals and wireless variants.
        // Portable fluid cells list fluids instead of items and keep the plain AE2 list.
        if (m.getType() == MEStorageMenu.PORTABLE_FLUID_CELL_TYPE) return;
        var state = sent.get(m);
        // The controller configuration is only read every ten ticks once it was sent.
        if (p.tickCount % 10 != 0 && state != null) return;
        var node = m.getGridNode();
        var machines = node == null || !node.isActive() ? List.<Terminal>of() : controllers(node);
        var revisions = new long[machines.size()];
        for (int i = 0; i < machines.size(); i++) revisions[i] = machines.get(i).revision;
        if (state != null && Arrays.equals(state.revisions(), revisions)) return;
        sent.put(m, new State(revisions));
        if (revisions.length == 0) {
            // The network lost its controllers, so the client drops the categories.
            if (state == null) return;
            send(p, m.containerId, 0, -1, 0, false, List.of());
            return;
        }
        var entries = new ArrayList<Terminal.Entry>();
        for (var t : machines) entries.addAll(t.cards);
        send(
                p,
                m.containerId,
                Arrays.hashCode(revisions),
                -1,
                entries.size(),
                machines.getFirst().multiple,
                entries);
    }

    /** Release the state of a terminal that was closed. */
    static void close(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer && event.getContainer() instanceof MEStorageMenu m)
            sent.remove(m);
    }

    /** All controllers of the network in a stable order. */
    private static List<Terminal> controllers(appeng.api.networking.IGridNode node) {
        var active = node.getGrid().getActiveMachines(Terminal.class);
        if (active.isEmpty()) return List.of();
        var list = new ArrayList<Terminal>(active.size());
        for (var t : active) if (!t.cards.isEmpty()) list.add(t);
        list.sort(
                Comparator.comparing((Terminal t) -> t.getLevel().dimension().location())
                        .thenComparing(Terminal::getBlockPos));
        return list;
    }
}
