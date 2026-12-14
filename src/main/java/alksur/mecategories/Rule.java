// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.mecategories;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.*;
import java.util.function.Predicate;

record Rule(String name, int mode, List<String> entries, boolean exact) {
    static final int BYTES = 18000;

    Rule(String name, int mode, List<String> entries) {
        this(name, mode, entries, false);
    }

    boolean fits() {
        return entries.size() <= MAX && entries.stream().mapToInt(String::length).sum() <= BYTES;
    }

    static final int MAX = 27;
    static final List<String> FLAGS =
            List.of(
                    "food",
                    "block",
                    "durable",
                    "enchanted",
                    "stackable",
                    "unstackable",
                    "damaged",
                    "worn",
                    "renamed",
                    "fuel",
                    "compost",
                    "equipment",
                    "fluid",
                    "maxench",
                    "smelt",
                    "smoke",
                    "blast");

    static Rule read(ItemStack stack) {
        var data =
                stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag()
                        .getCompound("me_category");
        var entries =
                data.getList("entries", Tag.TAG_STRING).stream()
                        .limit(MAX)
                        .map(Tag::getAsString)
                        .toList();
        return new Rule(
                data.getString("name"), data.getInt("mode"), entries, data.getBoolean("exact"));
    }

    void write(ItemStack stack) {
        var data = new CompoundTag();
        data.putString("name", name);
        data.putBoolean("exact", exact);
        data.putInt("mode", mode);
        var list = new ListTag();
        entries.forEach(s -> list.add(StringTag.valueOf(s)));
        data.put("entries", list);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("me_category", data));
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static boolean valid(String s, boolean attribute) {
        if (s.isBlank() || s.length() > BYTES) return false;
        if (!attribute) {
            if (s.startsWith("={")) return validTag(s.substring(1));
            var id = ResourceLocation.tryParse(s);
            return id != null && id.toString().equals(s) && BuiltInRegistries.ITEM.containsKey(id);
        }
        if (s.startsWith("!")) s = s.substring(1);
        if (s.startsWith("$")) return validTag(s.substring(1));
        if (s.matches("(name|author|copy|color|enchant|liquid|group|fill):.+")) return true;
        if (s.startsWith("@")) return s.substring(1).matches("[a-z0-9_.-]+");
        if (s.startsWith("#"))
            return s.length() > 1 && ResourceLocation.tryParse(s.substring(1)) != null;
        return FLAGS.contains(s);
    }

    // Rule strings are received from the editor. Reject malformed or deeply nested tags before
    // sharing them.
    static boolean validTag(String text) {
        if (!text.startsWith("{") || !text.endsWith("}")) return false;
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == 92) i++;
                else if (c == quote) quote = 0;
            } else if (c == 34 || c == 39) quote = c;
            else if (c == 123 || c == 91) {
                if (++depth > 48) return false;
            } else if (c == 125 || c == 93) depth--;
        }
        if (depth != 0 || quote != 0) return false;
        try {
            TagParser.parseTag(text);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    static boolean card(ItemStack s) {
        return !s.isEmpty()
                && (s.getItem() instanceof Card
                        || id(s).equals("create:filter")
                        || id(s).equals("create:attribute_filter"));
    }

    static ItemStack sample(String s, Level world) {
        try {
            if (s.startsWith("="))
                return ItemStack.parse(world.registryAccess(), TagParser.parseTag(s.substring(1)))
                        .orElse(ItemStack.EMPTY);
            var key = ResourceLocation.tryParse(s);
            if (key != null) return new ItemStack(BuiltInRegistries.ITEM.get(key));
        } catch (Exception ignored) {
        }
        return ItemStack.EMPTY;
    }

    static Predicate<ItemStack> compile(ItemStack filter, Level world, int depth) {
        if (depth >= 8) return s -> false;
        if (!(filter.getItem() instanceof Card))
            return card(filter) ? CreateBridge.filter(filter, world) : s -> false;
        Rule r = read(filter);
        var tests = new ArrayList<Predicate<ItemStack>>();
        for (String v : r.entries) {
            if (filter.is(Categories.LIST.get())) {
                var item = sample(v, world);
                if (item.isEmpty()) return s -> false;
                if (card(item)) tests.add(compile(item, world, depth + 1));
                else
                    tests.add(
                            s ->
                                    r.exact
                                            ? ItemStack.isSameItemSameComponents(s, item)
                                            : ItemStack.isSameItem(s, item));
            } else {
                boolean inv = v.startsWith("!");
                String key = inv ? v.substring(1) : v;
                Predicate<ItemStack> test;
                if (key.startsWith("$")) {
                    if (!net.neoforged.fml.ModList.get().isLoaded("create")) return s -> false;
                    test = CreateBridge.attribute(key, world);
                    if (test == null) return s -> false;
                } else test = s -> flag(key, s, world);
                tests.add(inv ? test.negate() : test);
            }
        }
        return item -> {
            try {
                return evaluate(item, tests, r.mode);
            } catch (RuntimeException ignored) {
                return false;
            }
        };
    }

    static boolean evaluate(ItemStack s, List<Predicate<ItemStack>> tests, int mode) {
        if (tests.isEmpty()) return false;
        for (var t : tests) {
            boolean hit = t.test(s);
            if (mode == 2 && !hit) return false;
            if (mode != 2 && hit) return mode == 0;
        }
        return mode != 0;
    }

    boolean matches(ItemStack stack) {
        List<Predicate<ItemStack>> tests = new ArrayList<>();
        for (String s : entries)
            tests.add(
                    item ->
                            s.startsWith("!")
                                    ? !flag(s.substring(1), item, null)
                                    : flag(s, item, null));
        return evaluate(stack, tests, mode);
    }

    static boolean flag(String s, ItemStack stack, Level level) {
        return switch (s) {
            case "unstackable" -> !stack.isStackable();
            case "damaged" -> stack.isDamaged();
            case "worn" -> stack.isDamaged() && stack.getDamageValue() > stack.getMaxDamage() * .75;
            case "renamed" -> stack.has(DataComponents.CUSTOM_NAME);
            case "fuel" -> stack.getBurnTime(RecipeType.SMELTING) > 0;
            case "equipment" -> Equipable.get(stack) != null;
            case "compost" -> ComposterBlock.getValue(stack) > 0;
            case "fluid" -> stack.getCapability(Capabilities.FluidHandler.ITEM) != null;
            case "maxench" ->
                    stack.getEnchantments().keySet().stream()
                            .anyMatch(
                                    h ->
                                            stack.getEnchantments().getLevel(h)
                                                    >= h.value().getMaxLevel());
            case "smelt" ->
                    level.getRecipeManager()
                            .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level)
                            .isPresent();
            case "smoke" ->
                    level.getRecipeManager()
                            .getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(stack), level)
                            .isPresent();
            case "blast" ->
                    level.getRecipeManager()
                            .getRecipeFor(RecipeType.BLASTING, new SingleRecipeInput(stack), level)
                            .isPresent();
            case "food" -> stack.has(DataComponents.FOOD);
            case "block" -> stack.getItem() instanceof BlockItem;
            case "durable" -> stack.isDamageableItem();
            case "enchanted" -> stack.isEnchanted();
            case "stackable" -> stack.isStackable();
            default -> {
                if (s.startsWith("@"))
                    yield BuiltInRegistries.ITEM
                            .getKey(stack.getItem())
                            .getNamespace()
                            .equals(s.substring(1));
                if (s.startsWith("#")) {
                    var id = ResourceLocation.tryParse(s.substring(1));
                    yield id != null && stack.is(TagKey.create(Registries.ITEM, id));
                }
                if (s.startsWith("group:")) {
                    var key = ResourceLocation.tryParse(s.substring(6));
                    var tab = key == null ? null : BuiltInRegistries.CREATIVE_MODE_TAB.get(key);
                    yield tab != null && tab.contains(stack);
                }
                if (s.matches("(name|author|copy|color|enchant|liquid|fill):.+"))
                    yield details(stack).contains(s);
                yield id(stack).equals(s);
            }
        };
    }

    static List<String> details(ItemStack stack) {
        var out = new ArrayList<String>();
        if (stack.has(DataComponents.CUSTOM_NAME))
            out.add("name:" + stack.getHoverName().getString());
        var book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (book != null) {
            out.add("author:" + book.author());
            out.add("copy:" + book.generation());
        }
        var color = stack.get(DataComponents.DYED_COLOR);
        if (color != null) out.add("color:" + Integer.toHexString(color.rgb()));
        var container = stack.get(DataComponents.CONTAINER);
        if (container != null) {
            long filled = container.nonEmptyStream().count();
            out.add("fill:" + (filled == 0 ? "empty" : filled >= 27 ? "full" : "partial"));
        }
        stack.getEnchantments()
                .keySet()
                .forEach(h -> h.unwrapKey().ifPresent(k -> out.add("enchant:" + k.location())));
        var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        if (handler != null)
            for (int i = 0; i < handler.getTanks(); i++) {
                var fluid = handler.getFluidInTank(i);
                if (!fluid.isEmpty())
                    out.add("liquid:" + BuiltInRegistries.FLUID.getKey(fluid.getFluid()));
            }
        return out;
    }
}
