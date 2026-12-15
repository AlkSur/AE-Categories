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

    private final ArrayList<String> titles = new ArrayList<>();
    private final ArrayList<UUID> headers = new ArrayList<>();
    private final ArrayList<GridInventoryEntry> slots = new ArrayList<>();
    private final ArrayList<ArrayList<GridInventoryEntry>> groups = new ArrayList<>();
    private final MatchCache<AEKey> matches = new MatchCache<>();
    private boolean[] present = new boolean[0], collapsed = new boolean[0];
    private List<Terminal.Entry> cards = List.of();
    private List<Predicate<ItemStack>> filters = List.of();
    private boolean multiple;
    private int cached = -1;
    private int slotPeak;
    private int[] groupPeaks = new int[0];
    private final Function<AEKey, int[]> classifier =
            k -> classify(k instanceof AEItemKey item ? item.getReadOnlyStack() : null, filters, multiple);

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
        matches.clear();
        cached = generation;
        filters =
                cards.stream()
                        .map(c -> Rule.compile(c.stack(), Minecraft.getInstance().level, 0))
                        .toList();
    }

    public boolean active() {
        return !cards.isEmpty();
    }

    public int size() {
        return slots.size();
    }

    public String title(int row) {
        return row >= 0 && row < titles.size() ? titles.get(row) : null;
    }

    public GridInventoryEntry get(int i) {
        return i >= 0 && i < slots.size() ? slots.get(i) : null;
    }

    public void toggle(int row) {
        if (row < 0 || row >= headers.size()) return;
        var id = headers.get(row);
        if (id != null) FoldState.toggle(id);
    }

    static int[] classify(ItemStack stack, List<Predicate<ItemStack>> predicates, boolean multi) {
        int count = predicates.size();
        if (stack == null) return new int[] {count};
        if (!multi) {
            for (int i = 0; i < count; i++) if (predicates.get(i).test(stack)) return new int[] {i};
            return new int[] {count};
        }
        int[] found = new int[count];
        int hits = 0;
        for (int i = 0; i < count; i++)
            if (predicates.get(i).test(stack)) found[hits++] = i;
        if (hits == 0) return new int[] {count};
        return hits == count ? found : Arrays.copyOf(found, hits);
    }

    public void rebuild(List<GridInventoryEntry> view, int width) {
        titles.clear();
        headers.clear();
        slots.clear();
        if (!active()) {
            groups.clear();
            return;
        }
        if (cached != generation) compileRules();
        int groupCount = cards.size() + 1;
        while (groups.size() > groupCount) groups.removeLast();
        while (groups.size() < groupCount) groups.add(new ArrayList<>());
        if (present.length != groupCount) {
            present = new boolean[groupCount];
            collapsed = new boolean[groupCount];
            groupPeaks = Arrays.copyOf(groupPeaks, groupCount);
        }
        var first = cards.getFirst().id();
        var otherId = new UUID(first.getLeastSignificantBits(), first.getMostSignificantBits());
        for (int i = 0; i < groupCount; i++) {
            groups.get(i).clear();
            present[i] = false;
            collapsed[i] = FoldState.contains(i == cards.size() ? otherId : cards.get(i).id());
        }
        for (var e : view) {
            if (e.getWhat() == null) continue;
            for (int i : matches.lookup(e.getWhat(), classifier)) {
                present[i] = true;
                if (!collapsed[i]) groups.get(i).add(e);
            }
        }
        matches.prune(view.size(), () -> {
            Set<AEKey> current = new HashSet<>();
            for (var entry : view) current.add(entry.getWhat());
            return current;
        });
        for (int i = 0; i < groupCount; i++) {
            var group = groups.get(i);
            if (!present[i]) {
                trimGroup(i, group);
                continue;
            }
            boolean other = i == cards.size();
            UUID id = other ? otherId : cards.get(i).id();
            String label = other ? Categories.tr("other").getString() : cards.get(i).name();
            int row = slots.size() / width;
            while (titles.size() <= row) titles.add(null);
            while (headers.size() <= row) headers.add(null);
            titles.set(row, (collapsed[i] ? "▸ " : "▾ ") + label);
            headers.set(row, id);
            // A collapsed category only keeps its header row.
            for (int c = 0; c < width; c++) slots.add(null);
            if (!collapsed[i]) slots.addAll(group);
            while (slots.size() % width != 0) slots.add(null);
            trimGroup(i, group);
        }
        trimSlots();
    }

    /** Give back the memory of a list that shrank a lot. */
    private void trimSlots() {
        if (slots.size() * 2 < slotPeak) {
            slots.trimToSize();
            slotPeak = slots.size();
        } else if (slots.size() > slotPeak) slotPeak = slots.size();
    }

    private void trimGroup(int index, ArrayList<GridInventoryEntry> group) {
        int peak = groupPeaks[index];
        if (group.size() * 2 < peak) {
            group.trimToSize();
            groupPeaks[index] = group.size();
        } else if (group.size() > peak) groupPeaks[index] = group.size();
    }
}
