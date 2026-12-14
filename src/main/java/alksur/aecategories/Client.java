// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import appeng.client.gui.me.common.Repo;
import appeng.menu.me.common.MEStorageMenu;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import java.util.*;

@EventBusSubscriber(modid = Categories.ID, value = Dist.CLIENT)
public class Client {
    private static final List<Terminal.Entry> pending = new ArrayList<>();

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Categories.MENU.get(), ManagementScreen::new);
        event.register(Categories.EDITOR.get(), Editor::new);
    }

    static void receive(Sync data) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.containerMenu.containerId != data.menu()) return;
        if (data.first()) pending.clear();
        pending.addAll(data.entries());
        if (!data.last()) return;
        var entries = List.copyOf(pending);
        pending.clear();
        if (player.containerMenu instanceof Management m) {
            m.page = entries;
            m.offset = data.offset();
            m.count = data.total();
            m.multiple = data.multiple();
            m.revision = data.revision();
            if (Minecraft.getInstance().screen instanceof ManagementScreen screen) screen.refresh();
        } else if (player.containerMenu instanceof MEStorageMenu m
                && m.getClientRepo() instanceof Repo repo) {
            // Terminals without the AE2 terminal screen keep the original item list.
            if (!Grouping.supported(repo)) return;
            Grouping.of(repo).configure(entries, data.multiple());
            repo.updateView();
        }
    }
}
