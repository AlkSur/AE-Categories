// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.*;

import java.util.List;

public class RuleTest {
    public static void main(String[] args) throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        net.neoforged.fml.loading.LoadingModList.of(
                List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        Bootstrap.bootStrap();
        var apple = new ItemStack(Items.APPLE);
        var stone = new ItemStack(Items.STONE);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        Rule list = new Rule("建材", 0, List.of("minecraft:stone"));
        check(list.matches(stone) && !list.matches(apple));
        check(new Rule("反选", 1, list.entries()).matches(apple));
        check(!new Rule("反选", 1, list.entries()).matches(stone));
        Rule any = new Rule("工具与食品", 0, List.of("durable", "food"));
        check(any.matches(apple) && any.matches(pick) && !any.matches(stone));
        Rule all = new Rule("原版方块", 2, List.of("@minecraft", "block", "stackable"));
        check(all.matches(stone) && !all.matches(pick) && !all.matches(apple));
        check(!new Rule("空", 1, List.of()).matches(stone));
        check(Rule.valid("#c:ingots", true) && !Rule.valid("unknown", true));
        check(!Rule.valid("@minecraft", false) && Rule.valid("minecraft:apple", false));
        check(new Rule("非方块", 0, List.of("!block")).matches(apple));
        check(!new Rule("非方块", 0, List.of("!block")).matches(stone));
        var tests =
                List.<java.util.function.Predicate<ItemStack>>of(
                        list::matches, all::matches, any::matches);
        check(java.util.Arrays.equals(Grouping.classify(stone, tests, false), new int[] {0}));
        check(java.util.Arrays.equals(Grouping.classify(stone, tests, true), new int[] {0, 1}));
        check(java.util.Arrays.equals(Grouping.classify(null, tests, true), new int[] {3}));
        check(
                java.util.Arrays.equals(
                        Grouping.classify(new ItemStack(Items.STICK), tests, false),
                        new int[] {3}));
        check(!new Rule("超限", 0, List.of("a".repeat(Rule.BYTES + 1))).fits());
        // The list index must answer like a test of every sample on its own.
        var plain = new java.util.HashMap<Item, Integer>();
        plain.put(Items.STONE, 1);
        plain.put(Items.DIRT, 1);
        var exact = new java.util.HashMap<Item, List<ItemStack>>();
        exact.put(Items.APPLE, List.of(new ItemStack(Items.APPLE)));
        var nested =
                List.<java.util.function.Predicate<ItemStack>>of(
                        s -> s.getItem() == Items.IRON_PICKAXE);
        var reference =
                List.<java.util.function.Predicate<ItemStack>>of(
                        s -> s.getItem() == Items.STONE,
                        s -> s.getItem() == Items.DIRT,
                        s -> ItemStack.isSameItemSameComponents(s, new ItemStack(Items.APPLE)),
                        s -> s.getItem() == Items.IRON_PICKAXE);
        for (var item : List.of(Items.STONE, Items.DIRT, Items.APPLE, Items.IRON_PICKAXE, Items.GOLDEN_APPLE)) {
            var stack = new ItemStack(item);
            for (int mode = 0; mode < 3; mode++)
                check(
                        Rule.listMatches(stack, plain, exact, nested, mode, 4)
                                == Rule.evaluate(stack, reference, mode));
        }
        check(Rule.valid("={id:\"minecraft:iron_ingot\",count:1}", false));
        check(!Rule.valid("={id:}", false));
        check(!Rule.valid("={" + "[".repeat(50) + "]".repeat(50) + "}", false));
        all.write(apple);
        check(Rule.read(apple.copy()).equals(all));
        var data =
                new net.minecraft.network.RegistryFriendlyByteBuf(
                        io.netty.buffer.Unpooled.buffer(), net.minecraft.core.RegistryAccess.EMPTY);
        var edit = new Edit(net.minecraft.world.InteractionHand.MAIN_HAND, true, all);
        Edit.CODEC.encode(data, edit);
        check(Edit.CODEC.decode(data).equals(edit));
        data.release();
        var cache = new Grouping.MatchCache<Integer>();
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        java.util.function.Function<Integer, int[]> classify = k -> {
            calls.incrementAndGet();
            return new int[] {k};
        };
        var live = new java.util.HashSet<Integer>();
        for (int i = 0; i < 100000; i++) {
            live.add(i);
            cache.lookup(i, classify);
        }
        cache.prune(live.size(), () -> live);
        cache.prune(1, () -> java.util.Set.of(1));
        for (int i = 0; i < 100000; i++) cache.lookup(i, classify);
        check(calls.get() == 100000);
        for (int i = 100000; i < 130000; i++) cache.lookup(i, classify);
        cache.prune(live.size(), () -> live);
        check(cache.size() == live.size());
        cache.clear();
        check(cache.size() == 0);
        var uuid = java.util.UUID.randomUUID();
        var old = List.of(new Terminal.Entry(uuid, "A", stone));
        var renamed = List.of(new Terminal.Entry(uuid, "B", stone.copy()));
        check(Grouping.sameRules(old, renamed, false, false));
        check(!Grouping.sameRules(old, renamed, false, true));
        check(!Grouping.sameRules(old, List.of(new Terminal.Entry(uuid, "A", apple)), false, false));
        java.util.function.Predicate<ItemStack> never = s -> { throw new AssertionError(); };
        check(Rule.listMatches(stone, plain, exact, List.of(never), 0, 4));
        check(!Rule.listMatches(stone, plain, exact, List.of(never), 1, 4));
        check(!Rule.listMatches(stone, plain, exact, List.of(never), 2, 4));
        check(Rule.listMatches(stone, java.util.Map.of(), java.util.Map.of(),
                List.of(s -> true, never), 0, 2));
        var access = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        // Standalone Bootstrap skips NeoForge's ModifyRegistriesEvent. Enable the two
        // vanilla registries used by the real stack codec in this isolated test JVM.
        var sync = net.neoforged.neoforge.registries.BaseMappedRegistry.class
                .getDeclaredMethod("setSync", boolean.class);
        sync.setAccessible(true);
        sync.invoke(net.minecraft.core.registries.BuiltInRegistries.ITEM, true);
        sync.invoke(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE, true);
        check(FilterBudget.stored(stone, access) > 0);
        check(FilterBudget.sendable(apple, access));
        check(FilterBudget.sendable(stone, access));
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("sample", "铁".repeat(18000));
        check(FilterBudget.measure(tag) > 54000);
        tag.putString("sample", "铁".repeat(23000));
        check(FilterBudget.measure(tag) == -1);
        tag.remove("sample");
        int emptySize = FilterBudget.measure(tag);
        tag.putByteArray("data", new byte[0]);
        int overhead = FilterBudget.measure(tag);
        check(overhead > emptySize);
        tag.putByteArray("data", new byte[FilterBudget.CARD - overhead]);
        check(FilterBudget.measure(tag) == FilterBudget.CARD);
        tag.putByteArray("data", new byte[FilterBudget.CARD - overhead + 1]);
        check(FilterBudget.measure(tag) == -1);
        tag.putByteArray("data", new byte[FilterBudget.CARD - 512]);
        var large = stone.copy();
        large.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(tag));
        check(FilterBudget.sendable(large, access) && FilterBudget.stored(large, access) > 0);
        var packet = new net.minecraft.network.RegistryFriendlyByteBuf(
                io.netty.buffer.Unpooled.buffer(), access);
        try {
            var entries = java.util.Collections.nCopies(FilterBudget.BATCH,
                    new Terminal.Entry(uuid, "铁".repeat(32), large));
            Sync.CODEC.encode(packet, new Sync(1, 2, -1, entries.size(), true, true, true, entries));
            check(packet.readableBytes() < 1024 * 1024);
            var decoded = Sync.CODEC.decode(packet);
            check(decoded.entries().size() == FilterBudget.BATCH && !packet.isReadable());
            check(ItemStack.isSameItemSameComponents(decoded.entries().getLast().stack(), large));
        } finally {
            packet.release();
        }
        tag.putByteArray("data", new byte[FilterBudget.CARD + 256]);
        var oversized = stone.copy();
        oversized.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(tag));
        check(FilterBudget.stored(oversized, access) < 0);
        check(!FilterBudget.sendable(oversized, access));
        var root = new net.minecraft.nbt.CompoundTag();
        var node = root;
        for (int i = 0; i < 49; i++) {
            var child = new net.minecraft.nbt.CompoundTag();
            node.put("nested", child);
            node = child;
        }
        check(FilterBudget.measure(root) == -1);
        long last = FilterBudget.CHUNK - FilterBudget.ENTRY_OVERHEAD - FilterBudget.CARD;
        check(FilterBudget.fits(last, FilterBudget.CARD));
        check(!FilterBudget.fits(last + 1, FilterBudget.CARD));
        check(!FilterBudget.fits(0, -1));
        check(!FilterBudget.fits(0, FilterBudget.CARD + 1));
        checkMembershipIndex();
        System.out.println("Rule checks passed");
    }

    private static void checkMembershipIndex() {
        var index = new Grouping.Members();
        var random = new java.util.Random(20261215);
        // Compare every lookup with an explicit list, reusing the same index as searches change.
        for (int stride : new int[] {1, 2, 7, 64, 65, 997, 100000, 3, 1}) {
            index.reset();
            check(index.size() == 0 && index.source(0) == -1);
            var expected = new java.util.ArrayList<Integer>();
            for (int i = 0; i < 100000; i++) {
                if (random.nextInt(stride) != 0 && i != 63 && i != 64 && i != 127) continue;
                expected.add(i);
                index.add(i);
            }
            check(index.size() == expected.size());
            check(index.source(-1) == -1 && index.source(expected.size()) == -1);
            for (int i = expected.size() - 1; i >= 0; i--)
                check(index.source(i) == expected.get(i));
        }
        index.reset();
        index.add(1000000);
        check(index.size() == 1 && index.source(0) == 1000000);
    }

    static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
}
