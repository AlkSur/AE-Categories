// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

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

    /** Compiled filters are reused between terminals and dropped after a data reload. */
    private record Compiled(String card, CompoundTag data, Level world, int depth) {}

    private static final Map<Compiled, Predicate<ItemStack>> COMPILED = new HashMap<>();
    private static Level cachedLevel;

    /** Drop every compiled filter, for example after a tag or recipe reload. */
    static void invalidate() {
        COMPILED.clear();
    }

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
        if (s.matches("(name|author|copy|color|enchant|liquid|fill):.+")) return true;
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
        if (world != cachedLevel) {
            // Filters of another level must not be reused.
            COMPILED.clear();
            cachedLevel = world;
        }
        var key =
                new Compiled(
                        id(filter),
                        filter.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                                .copyTag(),
                        world,
                        depth);
        var cached = COMPILED.get(key);
        if (cached != null) return cached;
        var compiled = build(filter, world, depth);
        COMPILED.put(key, compiled);
        return compiled;
    }

    private static Predicate<ItemStack> build(ItemStack filter, Level world, int depth) {
        Rule r = read(filter);
        if (filter.is(Categories.LIST.get())) return buildList(r, world, depth);
        var tests = new ArrayList<Predicate<ItemStack>>();
        for (String v : r.entries) {
            boolean inv = v.startsWith("!");
            String key = inv ? v.substring(1) : v;
            Predicate<ItemStack> test;
            if (key.startsWith("$")) {
                if (!net.neoforged.fml.ModList.get().isLoaded("create")) return s -> false;
                test = CreateBridge.attribute(key, world);
                if (test == null) return s -> false;
            } else test = compileFlag(key, world);
            tests.add(inv ? test.negate() : test);
        }
        return item -> {
            try {
                return evaluate(item, tests, r.mode);
            } catch (RuntimeException ignored) {
                return false;
            }
        };
    }

    /**
     * A list filter is matched through an index instead of testing every sample again. The
     * number of matching entries is counted, so the match modes keep their meaning.
     */
    private static Predicate<ItemStack> buildList(Rule r, Level world, int depth) {
        var plain = new HashMap<Item, Integer>();
        var exact = new HashMap<Item, List<ItemStack>>();
        var nested = new ArrayList<Predicate<ItemStack>>();
        for (String v : r.entries) {
            var item = sample(v, world);
            // A broken sample makes the whole filter unusable.
            if (item.isEmpty()) return s -> false;
            if (card(item)) {
                nested.add(compile(item, world, depth + 1));
                continue;
            }
            if (r.exact) exact.computeIfAbsent(item.getItem(), k -> new ArrayList<>()).add(item);
            else plain.merge(item.getItem(), 1, Integer::sum);
        }
        int total = r.entries.size();
        if (total == 0) return s -> false;
        return stack -> listMatches(stack, plain, exact, nested, r.mode, total);
    }

    /**
     * Match a list filter through its index. The number of matching entries decides the result,
     * so the match modes keep the meaning they have when every sample is tested on its own.
     */
    static boolean listMatches(
            ItemStack stack,
            Map<Item, Integer> plain,
            Map<Item, List<ItemStack>> exact,
            List<Predicate<ItemStack>> nested,
            int mode,
            int total) {
        int hits = 0;
        var count = plain.get(stack.getItem());
        if (count != null) hits += count;
        var stacks = exact.get(stack.getItem());
        if (stacks != null)
            for (var entry : stacks)
                if (ItemStack.isSameItemSameComponents(stack, entry)) hits++;
        for (var test : nested)
            if (test.test(stack)) hits++;
        if (mode == 0) return hits > 0;
        if (mode == 1) return hits == 0;
        return hits == total;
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
        return compileFlag(s, level).test(stack);
    }

    /** Resolve a single condition once instead of parsing it again for every item. */
    static Predicate<ItemStack> compileFlag(String s, Level level) {
        switch (s) {
            case "unstackable" -> {
                return stack -> !stack.isStackable();
            }
            case "damaged" -> {
                return ItemStack::isDamaged;
            }
            case "worn" -> {
                return stack ->
                        stack.isDamaged() && stack.getDamageValue() > stack.getMaxDamage() * .75;
            }
            case "renamed" -> {
                return stack -> stack.has(DataComponents.CUSTOM_NAME);
            }
            case "fuel" -> {
                return stack -> stack.getBurnTime(RecipeType.SMELTING) > 0;
            }
            case "equipment" -> {
                return stack -> Equipable.get(stack) != null;
            }
            case "compost" -> {
                return stack -> ComposterBlock.getValue(stack) > 0;
            }
            case "fluid" -> {
                return stack -> stack.getCapability(Capabilities.FluidHandler.ITEM) != null;
            }
            case "maxench" -> {
                return stack ->
                        stack.getEnchantments().keySet().stream()
                                .anyMatch(
                                        h ->
                                                stack.getEnchantments().getLevel(h)
                                                        >= h.value().getMaxLevel());
            }
            case "smelt" -> {
                return stack -> hasRecipe(stack, RecipeType.SMELTING, level, new SingleRecipeInput(stack));
            }
            case "smoke" -> {
                return stack -> hasRecipe(stack, RecipeType.SMOKING, level, new SingleRecipeInput(stack));
            }
            case "blast" -> {
                return stack -> hasRecipe(stack, RecipeType.BLASTING, level, new SingleRecipeInput(stack));
            }
            case "food" -> {
                return stack -> stack.has(DataComponents.FOOD);
            }
            case "block" -> {
                return stack -> stack.getItem() instanceof BlockItem;
            }
            case "durable" -> {
                return ItemStack::isDamageableItem;
            }
            case "enchanted" -> {
                return ItemStack::isEnchanted;
            }
            case "stackable" -> {
                return ItemStack::isStackable;
            }
            default -> {
            }
        }
        if (s.startsWith("@")) {
            String namespace = s.substring(1);
            return stack ->
                    BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(namespace);
        }
        if (s.startsWith("#")) {
            var id = ResourceLocation.tryParse(s.substring(1));
            if (id == null) return stack -> false;
            TagKey<Item> tag = TagKey.create(Registries.ITEM, id);
            return stack -> stack.is(tag);
        }
        if (s.startsWith("group:")) {
            var id = ResourceLocation.tryParse(s.substring(6));
            var tab = id == null ? null : BuiltInRegistries.CREATIVE_MODE_TAB.get(id);
            if (tab == null) return stack -> false;
            return tab::contains;
        }
        int colon = s.indexOf(':');
        if (colon > 0 && colon + 1 < s.length()) {
            String prefix = s.substring(0, colon);
            if (List.of("name", "author", "copy", "color", "enchant", "liquid", "fill")
                    .contains(prefix))
                return stack -> detail(stack, prefix, s);
        }
        var id = ResourceLocation.tryParse(s);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return stack -> false;
        var item = BuiltInRegistries.ITEM.get(id);
        return stack -> stack.getItem() == item;
    }

    /** Check a single stored detail without building the whole list of details. */
    private static boolean detail(ItemStack stack, String prefix, String expected) {
        switch (prefix) {
            case "name" -> {
                return stack.has(DataComponents.CUSTOM_NAME)
                        && ("name:" + stack.getHoverName().getString()).equals(expected);
            }
            case "author" -> {
                var book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
                return book != null && ("author:" + book.author()).equals(expected);
            }
            case "copy" -> {
                var book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
                return book != null && ("copy:" + book.generation()).equals(expected);
            }
            case "color" -> {
                var color = stack.get(DataComponents.DYED_COLOR);
                return color != null && ("color:" + Integer.toHexString(color.rgb())).equals(expected);
            }
            case "fill" -> {
                var container = stack.get(DataComponents.CONTAINER);
                if (container == null) return false;
                long filled = container.nonEmptyStream().count();
                String value = filled == 0 ? "empty" : filled >= 27 ? "full" : "partial";
                return ("fill:" + value).equals(expected);
            }
            case "enchant" -> {
                for (var h : stack.getEnchantments().keySet())
                    if (h.unwrapKey().isPresent()
                            && ("enchant:" + h.unwrapKey().get().location()).equals(expected))
                        return true;
                return false;
            }
            case "liquid" -> {
                var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
                if (handler == null) return false;
                for (int i = 0; i < handler.getTanks(); i++) {
                    var fluid = handler.getFluidInTank(i);
                    if (!fluid.isEmpty()
                            && ("liquid:" + BuiltInRegistries.FLUID.getKey(fluid.getFluid()))
                                    .equals(expected))
                        return true;
                }
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    private static <I extends RecipeInput, T extends Recipe<I>> boolean hasRecipe(
            ItemStack stack, RecipeType<T> type, Level level, I input) {
        if (level == null) return false;
        return level.getRecipeManager().getRecipeFor(type, input, level).isPresent();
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
