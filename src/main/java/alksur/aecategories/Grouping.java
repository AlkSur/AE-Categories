// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import appeng.api.stacks.*;
import appeng.client.gui.me.common.Repo;
import appeng.menu.me.common.GridInventoryEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.*;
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

    /**
     * A classification only depends on the filters, never on the current search. The cache is
     * therefore kept while the player searches and is only dropped when it grows past this
     * limit or when the filters, the tags or the recipes change.
     */
    private static final int MAX_CACHED_KEYS = 65536;

    /** Bumped on tag and recipe reloads so every open terminal drops stale results. */
    private static int generation;

    private final Map<Integer, UUID> headers = new HashMap<>();
    private final Map<Integer, String> titles = new HashMap<>();
    private final List<GridInventoryEntry> slots = new ArrayList<>();
    private final Map<AEKey, int[]> matches = new HashMap<>();
    private List<Terminal.Entry> cards = List.of();
    private List<Predicate<ItemStack>> filters = List.of();
    private boolean multiple;
    private int cached = -1;

    /** Drop the cached classifications of every terminal, for example after a data reload. */
    public static void invalidate() {
        generation++;
    }

    void configure(List<Terminal.Entry> cards, boolean multiple) {
        FoldState.load();
        this.cards = cards;
        this.multiple = multiple;
        // New filters mean new classifications.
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
        return titles.get(row);
    }

    public GridInventoryEntry get(int i) {
        return i >= 0 && i < slots.size() ? slots.get(i) : null;
    }

    public void toggle(int row) {
        var id = headers.get(row);
        if (id != null) FoldState.toggle(id);
    }

    static int[] classify(ItemStack stack, List<Predicate<ItemStack>> predicates, boolean multi) {
        var result = new ArrayList<Integer>();
        if (stack != null)
            for (int i = 0; i < predicates.size(); i++) {
                if (predicates.get(i).test(stack)) {
                    if (!multi) return new int[] {i};
                    result.add(i);
                }
            }
        if (result.isEmpty()) return new int[] {predicates.size()};
        return result.stream().mapToInt(i -> i).toArray();
    }

    public void rebuild(List<GridInventoryEntry> view, int width) {
        headers.clear();
        titles.clear();
        slots.clear();
        if (!active()) return;
        if (cached != generation) {
            matches.clear();
            cached = generation;
        }
        // The cache no longer follows the size of the filtered list, so a search keeps the
        // results of the items that are still visible.
        if (matches.size() > MAX_CACHED_KEYS) matches.clear();
        var groups = new ArrayList<List<GridInventoryEntry>>();
        for (int i = 0; i <= cards.size(); i++) groups.add(new ArrayList<>());
        for (var e : view) {
            if (e.getWhat() == null) continue;
            int[] indices =
                    matches.computeIfAbsent(
                            e.getWhat(),
                            k ->
                                    classify(
                                            k instanceof AEItemKey item
                                                    ? item.getReadOnlyStack()
                                                    : null,
                                            filters,
                                            multiple));
            for (int i : indices) groups.get(i).add(e);
        }
        for (int i = 0; i < groups.size(); i++) {
            var group = groups.get(i);
            if (group.isEmpty()) continue;
            boolean other = i == cards.size();
            UUID id =
                    other
                            ? new UUID(
                                    cards.getFirst().id().getLeastSignificantBits(),
                                    cards.getFirst().id().getMostSignificantBits())
                            : cards.get(i).id();
            String label = other ? Categories.tr("other").getString() : cards.get(i).name();
            int row = slots.size() / width;
            headers.put(row, id);
            titles.put(row, (FoldState.contains(id) ? "▸ " : "▾ ") + label);
            slots.addAll(Collections.nCopies(width, null));
            if (!FoldState.contains(id)) slots.addAll(group);
            while (slots.size() % width != 0) slots.add(null);
        }
    }
}
