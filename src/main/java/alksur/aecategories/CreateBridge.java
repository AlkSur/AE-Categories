// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute;

import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.*;
import java.util.function.Predicate;

final class CreateBridge {
    static Predicate<ItemStack> filter(ItemStack stack, Level level) {
        var f = FilterItemStack.of(stack);
        return s -> {
            try {
                return f.test(level, s);
            } catch (RuntimeException ex) {
                return false;
            }
        };
    }

    static void collect(ItemStack sample, Level level, List<String> out) {
        for (var a : ItemAttribute.getAllAttributes(sample, level)) {
            String key = "$" + ItemAttribute.saveStatic(a, level.registryAccess());
            if (!out.contains(key)) out.add(key);
        }
    }

    static ItemAttribute decode(String key, Level level) {
        try {
            return ItemAttribute.loadStatic(
                    TagParser.parseTag(key.substring(1)), level.registryAccess());
        } catch (Exception ex) {
            return null;
        }
    }

    static String describe(String key, Level level) {
        var a = decode(key, level);
        return a == null ? "?" : a.format(false).getString();
    }

    static Predicate<ItemStack> attribute(String key, Level level) {
        var a = decode(key, level);
        return a == null ? null : s -> a.appliesTo(s, level);
    }
}
