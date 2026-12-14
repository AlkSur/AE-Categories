// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import appeng.api.networking.GridFlags;
import appeng.blockentity.grid.AENetworkedBlockEntity;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public class Terminal extends AENetworkedBlockEntity implements MenuProvider {
    record Entry(UUID id, String name, ItemStack stack) {}

    final List<Entry> cards = new ArrayList<>();
    boolean multiple;
    long revision = java.util.concurrent.ThreadLocalRandom.current().nextLong();

    public Terminal(BlockPos pos, BlockState state) {
        super(Categories.TYPE.get(), pos, state);
        getMainNode().setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0.5);
    }

    @Override
    protected Item getItemFromBlockEntity() {
        return Categories.TERMINAL.get();
    }

    @Override
    public net.minecraft.network.chat.Component getDisplayName() {
        return getName();
    }

    @Override
    public Management createMenu(int id, Inventory inv, Player player) {
        return new Management(id, inv, this);
    }

    private boolean ready;

    @Override
    public void onReady() {
        super.onReady();
        ready = true;
        refreshOnlineState();
    }

    @Override
    public void onChunkUnloaded() {
        // AE2 destroys the node here and can notify us before isRemoved() becomes true.
        ready = false;
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        ready = false;
        super.setRemoved();
    }

    @Override
    public void onMainNodeStateChanged(appeng.api.networking.IGridNodeListener.State reason) {
        refreshOnlineState();
    }

    private void refreshOnlineState() {
        if (!ready || isRemoved() || !(level instanceof net.minecraft.server.level.ServerLevel server)
                || !server.getServer().isRunning()) return;
        // A neighboring node can also disappear during unload. Never request a chunk here.
        var chunk = server.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
        if (chunk == null || chunk.getBlockEntities().get(worldPosition) != this) return;
        var state = chunk.getBlockState(worldPosition);
        boolean active = getMainNode().isActive();
        if (state.is(Categories.BLOCK.get()) && state.getValue(TerminalBlock.ONLINE) != active)
            level.setBlock(worldPosition, state.setValue(TerminalBlock.ONLINE, active), 2);
    }

    void changed() {
        revision++;
        setChanged();
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        var list = new ListTag();
        for (var card : cards) {
            var n = new CompoundTag();
            n.putUUID("id", card.id);
            n.putString("name", card.name);
            n.put("stack", card.stack.save(provider));
            list.add(n);
        }
        tag.putBoolean("Multiple", multiple);
        tag.put("Filters", list);
    }

    @Override
    public void loadTag(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadTag(tag, provider);
        multiple = tag.getBoolean("Multiple");
        cards.clear();
        for (var entry : tag.getList("Filters", Tag.TAG_COMPOUND)) {
            var n = (CompoundTag) entry;
            if (n.hasUUID("id"))
                ItemStack.parse(provider, n.getCompound("stack"))
                        .ifPresent(
                                s -> cards.add(new Entry(n.getUUID("id"), n.getString("name"), s)));
        }
        revision++;
    }
}
