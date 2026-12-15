// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.*;

import java.util.List;

public class RuleTest {
    public static void main(String[] args) {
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
        System.out.println("Rule checks passed");
    }

    static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
}
