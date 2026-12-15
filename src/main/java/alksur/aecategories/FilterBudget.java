// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Local safety margins for our own data, not vanilla chunk or packet limits. */
final class FilterBudget {
    static final int CARD = 64 * 1024;
    static final int CHUNK = 512 * 1024;
    // Compound framing, UUID and a full 32-character modified UTF-8 name, even after a rename.
    static final int ENTRY_OVERHEAD = 192;
    static final int BATCH = 8;

    private FilterBudget() {}

    static boolean fits(long used, int bytes) {
        return used >= 0 && bytes > 0 && bytes <= CARD && used <= CHUNK - ENTRY_OVERHEAD - bytes;
    }

    static int stored(ItemStack stack, RegistryAccess access) {
        try {
            return measure((CompoundTag) stack.save(access));
        } catch (RuntimeException failure) {
            return -1;
        }
    }

    static int measure(CompoundTag tag) {
        if (!shallow(tag, 0)) return -1;
        try (var output = new DataOutputStream(OutputStream.nullOutputStream())) {
            NbtIo.write(tag, output);
            return output.size() <= CARD ? output.size() : -1;
        } catch (IOException | RuntimeException failure) {
            return -1;
        }
    }

    private static boolean shallow(Tag tag, int depth) {
        if (depth > 48) return false;
        // NBT uses Java modified UTF-8. Some writers substitute an empty string on overflow.
        if (tag instanceof StringTag string) return validUtf(string.getAsString());
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys())
                if (!validUtf(key) || !shallow(compound.get(key), depth + 1)) return false;
        } else if (tag instanceof ListTag list) {
            for (Tag child : list)
                if (!shallow(child, depth + 1)) return false;
        }
        return true;
    }

    private static boolean validUtf(String text) {
        if (text.length() <= 65535 / 3) return true;
        int bytes = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            bytes += c == 0 || c > 127 ? (c > 2047 ? 3 : 2) : 1;
            if (bytes > 65535) return false;
        }
        return true;
    }

    // Data components can have different disk and network codecs. Check both independently.
    static boolean sendable(ItemStack stack, RegistryAccess access) {
        var buffer = Unpooled.buffer(256, CARD);
        try {
            ItemStack.STREAM_CODEC.encode(new RegistryFriendlyByteBuf(buffer, access), stack);
            return buffer.readableBytes() <= CARD;
        } catch (RuntimeException failure) {
            return false;
        } finally {
            buffer.release();
        }
    }
}
