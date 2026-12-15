// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import appeng.api.stacks.*;
import appeng.client.gui.me.common.Repo;
import appeng.menu.me.common.GridInventoryEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

public final class Grouping {
    public interface Access {
        Grouping aecategories$groups();

        boolean aecategories$supported();
    }

    public static Grouping of(Repo r) {
        return ((Access) r).aecategories$groups();
    }

    /**
     * Categories need AE2's own terminal screen to draw the headers, size the scrollbar and
     * handle the header clicks. Terminals that use the storage list in another way keep the
     * original AE2 item list.
     */
    public static boolean supported(Repo r) {
        return ((Access) r).aecategories$supported();
    }

    // Keep the active view even when it exceeds the usual budget. Evict only stale keys.
    static final class MatchCache<K> {
        private final Map<K, int[]> values = new HashMap<>();
        private int limit = 65536;

        int[] lookup(K key, Function<K, int[]> classifier) {
            return values.computeIfAbsent(key, classifier);
        }

        void prune(int visible, java.util.function.Supplier<Set<K>> current) {
            if (values.size() <= limit) return;
            values.keySet().retainAll(current.get());
            limit = Math.max(65536, visible + visible / 4);
        }

        int size() { return values.size(); }
        void clear() { values.clear(); }
    }

    /** Bumped on tag and recipe reloads so every open terminal drops stale results. */
    private static int generation;

    // Each non-empty 64-slot block stores a membership mask and its cumulative count.
    // Repeated matches never copy the corresponding GridInventoryEntry or its components.
    static final class Members {
        private int[] blocks = new int[1], ends = new int[1];
        private long[] masks = new long[1];
        private int used;

        void reset() {
            if (blocks.length > 32 && used < blocks.length / 4) resize(Math.max(4, used * 2));
            used = 0;
        }

        private void resize(int n) {
            blocks = Arrays.copyOf(blocks, n);
            ends = Arrays.copyOf(ends, n);
            masks = Arrays.copyOf(masks, n);
        }

        // Called once per matching source index, in AE2 sort order.
        void add(int source) {
            int block = source >>> 6;
            if (used == 0 || blocks[used - 1] != block) {
                if (used == blocks.length) resize(used * 2);
                blocks[used] = block;
                masks[used] = 0;
                ends[used] = size();
                used++;
            }
            masks[used - 1] |= 1L << (source & 63);
            ends[used - 1]++;
        }

        int size() { return used == 0 ? 0 : ends[used - 1]; }

        int source(int index) {
            if (index < 0 || index >= size()) return -1;
            int b = Arrays.binarySearch(ends, 0, used, index + 1);
            if (b < 0) b = ~b;
            int bit = index - (b == 0 ? 0 : ends[b - 1]);
            return (blocks[b] << 6) + Long.numberOfTrailingZeros(Long.expand(1L << bit, masks[b]));
        }
    }

    private final ArrayList<Members> groups = new ArrayList<>();
    private final MatchCache<AEKey> matches = new MatchCache<>();
    private List<GridInventoryEntry> view = List.of();
    private AEKey[] order = new AEKey[0];
    private int[] rows = new int[0], visible = new int[0];
    private UUID[] ids = new UUID[0];
    private String[] labels = new String[0];
    private int count, width, size;
    private boolean indexed;
    private List<Terminal.Entry> cards = List.of();
    private List<Predicate<ItemStack>> filters = List.of();
    private boolean multiple;
    private int cached = -1;
    private int[] scratch = new int[0], previous = new int[0];
    private final Function<AEKey, int[]> classifier = key -> {
        var stack = key instanceof AEItemKey item ? item.getReadOnlyStack() : null;
        int hits = collect(stack, filters, multiple, scratch);
        // Consecutive items often have exactly the same set of matching filters.
        if (previous.length != hits || !Arrays.equals(previous, 0, hits, scratch, 0, hits))
            previous = Arrays.copyOf(scratch, hits);
        return previous;
    };

    /** Drop the cached classifications of every terminal, for example after a data reload. */
    public static void invalidate() {
        generation++;
    }

    void configure(List<Terminal.Entry> cards, boolean multiple) {
        FoldState.load();
        boolean reuse = cached == generation && sameRules(this.cards, cards, this.multiple, multiple);
        this.cards = cards;
        this.multiple = multiple;
        if (!reuse) compileRules();
    }

    static boolean sameRules(List<Terminal.Entry> old, List<Terminal.Entry> next,
            boolean before, boolean after) {
        if (before != after || old.size() != next.size()) return false;
        for (int i = 0; i < old.size(); i++) {
            var a = old.get(i);
            var b = next.get(i);
            if (!a.id().equals(b.id()) || !ItemStack.isSameItemSameComponents(a.stack(), b.stack()))
                return false;
        }
        return true;
    }

    private void compileRules() {
        indexed = false;
        matches.clear();
        scratch = new int[multiple ? Math.max(1, cards.size()) : 1];
        previous = new int[0];
        cached = generation;
        filters =
                cards.stream()
                        .map(c -> Rule.compile(c.stack(), Minecraft.getInstance().level, 0))
                        .toList();
    }

    public boolean active() {
        return !cards.isEmpty();
    }

    public int size() { return size; }

    public String title(int row) {
        int header = Arrays.binarySearch(rows, 0, count, row);
        return header < 0 ? null : labels[header];
    }

    public GridInventoryEntry get(int slot) {
        if (slot < 0 || slot >= size) return null;
        int header = Arrays.binarySearch(rows, 0, count, slot / width);
        if (header >= 0) return null;
        int section = ~header - 1;
        int offset = slot - (rows[section] + 1) * width;
        int source = groups.get(visible[section]).source(offset);
        return source < 0 ? null : view.get(source);
    }

    public void toggle(int row) {
        int header = Arrays.binarySearch(rows, 0, count, row);
        if (header < 0) return;
        FoldState.toggle(ids[header]);
        layout();
    }

    static int[] classify(ItemStack stack, List<Predicate<ItemStack>> predicates, boolean multi) {
        int[] output = new int[Math.max(1, predicates.size())];
        return Arrays.copyOf(output, collect(stack, predicates, multi, output));
    }

    private static int collect(ItemStack stack, List<Predicate<ItemStack>> tests, boolean multi, int[] out) {
        int hits = 0;
        if (stack != null) {
            for (int i = 0; i < tests.size(); i++) {
                if (!tests.get(i).test(stack)) continue;
                out[hits++] = i;
                if (!multi) break;
            }
        }
        if (hits == 0) out[hits++] = tests.size();
        return hits;
    }

    private boolean sameOrder(List<GridInventoryEntry> entries) {
        if (!indexed || order.length != entries.size()) return false;
        for (int i = 0; i < order.length; i++)
            if (!Objects.equals(order[i], entries.get(i).getWhat())) return false;
        return true;
    }

    public void rebuild(List<GridInventoryEntry> entries, int width) {
        if (!active() || width <= 0) {
            view = List.of();
            count = size = 0;
            indexed = false;
            groups.clear();
            order = new AEKey[0];
            return;
        }
        if (cached != generation) compileRules();
        this.width = width;
        view = entries;
        // A quantity change can replace entries without changing their key order.
        // Read the current entries for clicks even when reusing membership indexes.
        if (!sameOrder(entries)) {
            int n = cards.size() + 1;
            while (groups.size() > n) groups.removeLast();
            while (groups.size() < n) groups.add(new Members());
            for (var group : groups) group.reset();
            if (order.length != entries.size()) order = new AEKey[entries.size()];
            for (int i = 0; i < entries.size(); i++) {
                var key = order[i] = entries.get(i).getWhat();
                if (key == null) continue;
                for (int match : matches.lookup(key, classifier)) groups.get(match).add(i);
            }
            matches.prune(order.length, () -> new HashSet<>(Arrays.asList(order)));
            indexed = true;
        }
        layout();
    }

    // Store just one starting row per non-empty category, including folded ones.
    private void layout() {
        int n = groups.size();
        if (rows.length != n) {
            rows = new int[n];
            visible = new int[n];
            ids = new UUID[n];
            labels = new String[n];
        }
        int row = 0;
        count = 0;
        for (int i = 0; i < n; i++) {
            int members = groups.get(i).size();
            if (members == 0) continue;
            boolean other = i == cards.size();
            UUID id = cards.get(other ? 0 : i).id();
            if (other) id = new UUID(id.getLeastSignificantBits(), id.getMostSignificantBits());
            boolean folded = FoldState.contains(id);
            String label = other ? Categories.tr("other").getString() : cards.get(i).name();
            ids[count] = id;
            visible[count] = i;
            labels[count] = (folded ? "▸ " : "▾ ") + label;
            rows[count++] = row++;
            if (!folded) row += Math.ceilDiv(members, width);
        }
        size = row * width;
    }
}
