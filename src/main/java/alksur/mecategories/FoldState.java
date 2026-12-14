// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.mecategories;

import com.mojang.logging.LogUtils;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Client preference. A controller assigns each installed filter a stable UUID. */
final class FoldState {
    private static final Set<UUID> collapsed = new LinkedHashSet<>();
    private static Path file;

    static void load() {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        Path target =
                FMLPaths.CONFIGDIR.get().resolve("mecategories").resolve(player.getUUID() + ".txt");
        if (target.equals(file)) return;
        file = target;
        collapsed.clear();
        if (!Files.isRegularFile(file)) return;
        try (var lines = Files.lines(file)) {
            lines.forEach(
                    line -> {
                        try {
                            collapsed.add(UUID.fromString(line));
                        } catch (IllegalArgumentException ignored) {
                        }
                    });
        } catch (IOException error) {
            LogUtils.getLogger().warn("Could not read ME category preferences", error);
        }
    }

    static boolean contains(UUID id) {
        return collapsed.contains(id);
    }

    static void toggle(UUID id) {
        if (!collapsed.add(id)) collapsed.remove(id);
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, collapsed.stream().map(UUID::toString).toList());
        } catch (IOException error) {
            LogUtils.getLogger().warn("Could not save ME category preferences", error);
        }
    }
}
