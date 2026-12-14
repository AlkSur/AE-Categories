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
                        for (var e : m.entries) {
                            b.writeUUID(e.id());
                            b.writeUtf(e.name(), 32);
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
                        for (int n = b.readVarInt(); n > 0; n--)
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
        int i = 0;
        do {
            int end = Math.min(entries.size(), i + 8);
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
                            List.copyOf(entries.subList(i, end))));
            i = end;
        } while (i < entries.size());
    }

    private static final Map<MEStorageMenu, List<Long>> sent = new WeakHashMap<>();

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)
                || !(p.containerMenu instanceof MEStorageMenu m)) return;
        // Every ME storage menu shows the standard storage item list, so categories apply to
        // ME terminals, crafting terminals, pattern encoding terminals and wireless variants.
        // Portable fluid cells list fluids instead of items and keep the plain AE2 list.
        if (m.getType() == MEStorageMenu.PORTABLE_FLUID_CELL_TYPE) return;
        if (p.tickCount % 10 != 0 && sent.containsKey(m)) return;
        var node = m.getGridNode();
        var machines =
                node == null || !node.isActive()
                        ? List.<Terminal>of()
                        : node.getGrid().getActiveMachines(Terminal.class).stream()
                                .filter(t -> !t.cards.isEmpty())
                                .sorted(
                                        Comparator.comparing(
                                                        (Terminal t) ->
                                                                t.getLevel().dimension().location())
                                                .thenComparing(Terminal::getBlockPos))
                                .toList();
        var versions = machines.stream().map(t -> t.revision).toList();
        var old = sent.put(m, versions);
        if (versions.equals(old) || old == null && versions.isEmpty()) return;
        var entries = machines.stream().flatMap(t -> t.cards.stream()).toList();
        send(
                p,
                m.containerId,
                versions.hashCode(),
                -1,
                entries.size(),
                !machines.isEmpty() && machines.getFirst().multiple,
                entries);
    }
}
