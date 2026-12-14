// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.mecategories;

import static alksur.mecategories.Categories.tr;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.*;

/** A reference stack and its candidate attributes are transient. Only selected rules are saved. */
final class AttributePanel {
    private static final int INK = 0xff413f54, EDGE = 0xff73758e, PAPER = 0xffececf3;
    private static final int ROWS = 3, OPTIONS = 9;
    private final Minecraft mc = Minecraft.getInstance();
    private final Font font = mc.font;
    private final List<String> rules;
    private final List<String> choices = new ArrayList<>();
    private final Map<String, String> labels = new HashMap<>();
    private final boolean create = ModList.get().isLoaded("create");
    private ItemStack reference = ItemStack.EMPTY;
    private int choice, firstChoice, firstRule;
    private boolean open;

    AttributePanel(List<String> rules) {
        this.rules = rules;
    }

    void sample(ItemStack stack) {
        reference = stack.copyWithCount(1);
        open = false;
        choice = firstChoice = 0;
        choices.clear();
        labels.clear();
        if (stack.isEmpty()) return;
        if (create) CreateBridge.collect(reference, mc.level, choices);
        else {
            choices.add("@" + Rule.id(reference).split(":")[0]);
            reference.getTags().map(t -> "#" + t.location()).sorted().forEach(choices::add);
            for (var flag : Rule.FLAGS) if (Rule.flag(flag, reference, mc.level)) choices.add(flag);
            choices.addAll(Rule.details(reference));
            var tabs = BuiltInRegistries.CREATIVE_MODE_TAB;
            for (var tab : tabs)
                if (tab.contains(reference)) choices.add("group:" + tabs.getKey(tab));
        }
        choices.removeIf(k -> !Rule.valid(k, true));
    }

    private String label(String key) {
        return labels.computeIfAbsent(
                key,
                k -> {
                    if (k.startsWith("$"))
                        return create
                                ? CreateBridge.describe(k, mc.level)
                                : tr("missing_create").getString();
                    if (Rule.FLAGS.contains(k)) return tr(k).getString();
                    if (k.startsWith("#")) return tr("tag_is", k).getString();
                    if (k.startsWith("@")) return tr("mod_is", k.substring(1)).getString();
                    int i = k.indexOf(':');
                    return i > 0
                            ? tr("attr_" + k.substring(0, i), k.substring(i + 1)).getString()
                            : k;
                });
    }

    private String clipped(String s, int width) {
        return font.width(s) <= width
                ? s
                : font.plainSubstrByWidth(s, width - font.width("…")) + "…";
    }

    private int maxRule() {
        return Math.max(0, rules.size() - ROWS);
    }

    private int maxChoice() {
        return Math.max(0, choices.size() - OPTIONS);
    }

    private void moveRule(int d) {
        firstRule = Math.clamp(firstRule + d, 0, maxRule());
    }

    private void choose(int n) {
        choice = Math.clamp(n, 0, choices.size() - 1);
        firstChoice =
                Math.clamp(
                        firstChoice,
                        Math.max(0, choice - OPTIONS + 1),
                        Math.min(choice, maxChoice()));
    }

    private boolean canAdd(boolean invert) {
        if (choices.isEmpty()) return false;
        var k = choices.get(choice);
        return !rules.contains(invert ? "!" + k : k)
                && (rules.size() < Rule.MAX || rules.contains(invert ? k : "!" + k));
    }

    private void add(boolean invert) {
        if (!canAdd(invert)) return;
        String k = choices.get(choice);
        int opposite = rules.indexOf(invert ? k : "!" + k);
        String value = invert ? "!" + k : k;
        if (opposite >= 0) {
            rules.set(opposite, value);
            firstRule = Math.clamp(opposite - 1, 0, maxRule());
        } else {
            rules.add(value);
            firstRule = maxRule();
        }
    }

    boolean scroll(int x, int y, double delta) {
        if (delta == 0) return false;
        int step = delta > 0 ? -1 : 1;
        if (open) {
            firstChoice = Math.clamp(firstChoice + step, 0, maxChoice());
            return true;
        }
        if (x < 8 || x >= 246) return false;
        if (y >= 42 && y < 63 && !choices.isEmpty()) {
            choose(choice + step);
            return true;
        }
        if (y >= 65 && y < 135) {
            moveRule(step);
            return true;
        }
        return false;
    }

    boolean key(int key) {
        if (!open) return false;
        if (key == 256 || key == 257 || key == 335) open = false;
        if (key == 264 || key == 265) choose(choice + (key == 264 ? 1 : -1));
        return true;
    }

    private int optionAt(int x, int y) {
        if (x < 9 || x >= 245 || y < 65) return -1;
        int r = (y - 65) / 14;
        return r < OPTIONS && firstChoice + r < choices.size() ? firstChoice + r : -1;
    }

    boolean click(int x, int y, int button) {
        if (open) {
            int row = optionAt(x, y);
            if (row >= 0 && button == 0) choose(row);
            open = false;
            return true;
        }
        if (x < 8 || x >= 246) return false;
        if (y >= 42 && y < 63) {
            if (x < 29) {
                if (button == 1) sample(ItemStack.EMPTY);
            } else if (x < 166 && !choices.isEmpty()) {
                open = true;
                firstChoice = Math.clamp(choice - 3, 0, maxChoice());
            } else if (button == 0 && x >= 168) add(x >= 208);
            return true;
        }
        if (button == 0 && y >= 66 && y < 80 && x >= 214) {
            moveRule(x < 230 ? -1 : 1);
            return true;
        }
        if (button == 0 && y >= 82 && y < 133 && x >= 228) {
            int index = firstRule + (y - 82) / 17;
            if (index < rules.size()) {
                rules.remove(index);
                moveRule(0);
            }
            return true;
        }
        return false;
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    private void action(
            GuiGraphics g,
            int x,
            int y,
            int w,
            int h,
            String text,
            boolean hover,
            boolean enabled,
            int color) {
        int bg = !enabled ? 0xffbcbeca : hover ? 0xffeef7ff : 0xffdddfea;
        box(g, x, y, w, h, bg);
        if (enabled) g.hLine(x + 1, x + w - 2, y + 1, 0xfffafaff);
        g.drawString(
                font,
                text,
                x + (w - font.width(text)) / 2,
                y + (h - 8) / 2,
                enabled ? color : 0xff86899d,
                false);
    }

    void draw(GuiGraphics g, int left, int top, int mx, int my) {
        int x = mx - left, y = my - top;
        moveRule(0);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        String tip = null;
        boolean hover = !open && y >= 42 && y < 63;
        box(g, 8, 42, 20, 20, 0xff989cb4);
        if (!reference.isEmpty()) g.renderItem(reference, 10, 44);
        else g.drawString(font, "+", 15, 48, PAPER, false);
        if (hover && x >= 8 && x < 28)
            tip =
                    reference.isEmpty()
                            ? tr("sample").getString()
                            : reference.getHoverName().getString()
                                    + " · "
                                    + tr("remove_sample").getString();
        String current =
                choices.isEmpty()
                        ? tr(reference.isEmpty() ? "sample" : "no_choices").getString()
                        : label(choices.get(choice));
        box(g, 31, 42, 134, 20, hover && x >= 31 && x < 165 ? 0xffffffff : PAPER);
        g.drawString(font, clipped(current, 113), 36, 48, INK, false);
        g.drawString(font, open ? "▲" : "▼", 153, 48, EDGE, false);
        if (hover && x >= 31 && x < 165 && !choices.isEmpty())
            tip = current + "\n" + tr("choose_tip").getString();
        for (int i = 0; i < 2; i++) {
            int sx = 168 + 40 * i;
            boolean over = hover && x >= sx && x < sx + 38;
            action(
                    g,
                    sx,
                    42,
                    38,
                    20,
                    tr(i == 0 ? "include" : "exclude").getString(),
                    over,
                    canAdd(i == 1),
                    i == 0 ? 0xff196050 : 0xff8f3e49);
            if (over) tip = tr(i == 0 ? "include_tip" : "exclude_tip").getString();
        }
        String count = tr("applied").getString() + "  " + rules.size() + "/" + Rule.MAX;
        g.drawString(font, count, 9, 69, INK, false);
        g.hLine(15 + font.width(count), maxRule() > 0 ? 209 : 245, 73, 0xff9b9eb4);
        if (maxRule() > 0) {
            action(
                    g,
                    214,
                    66,
                    15,
                    14,
                    "▲",
                    x >= 214 && x < 229 && y >= 66 && y < 80,
                    firstRule > 0,
                    INK);
            action(
                    g,
                    231,
                    66,
                    15,
                    14,
                    "▼",
                    x >= 231 && x < 246 && y >= 66 && y < 80,
                    firstRule < maxRule(),
                    INK);
        }
        box(g, 8, 82, 238, 52, 0xffb5b8ca);
        if (rules.isEmpty()) {
            var hint = tr("no_rules").getString();
            g.drawString(font, hint, 127 - font.width(hint) / 2, 104, INK, false);
        }
        for (int i = 0; i < ROWS && firstRule + i < rules.size(); i++) {
            int sy = 83 + i * 17;
            String v = rules.get(firstRule + i);
            boolean inv = v.startsWith("!");
            String desc = label(inv ? v.substring(1) : v);
            boolean over = !open && x >= 9 && x < 245 && y >= sy && y < sy + 16;
            g.fill(9, sy, 245, sy + 16, over ? 0xfff6f7ff : 0xffe0e2eb);
            int color = inv ? 0xff913849 : 0xff1b6352;
            g.fill(9, sy, 11, sy + 16, color);
            g.drawString(font, tr(inv ? "negative" : "positive"), 15, sy + 4, color, false);
            g.drawString(font, clipped(desc, 177), 47, sy + 4, INK, false);
            if (over && x >= 228) g.fill(228, sy, 245, sy + 16, 0xffffd4d4);
            g.drawString(font, "×", 233, sy + 4, over && x >= 228 ? 0xffa0192a : EDGE, false);
            if (over)
                tip =
                        x >= 228
                                ? tr("remove_rule").getString()
                                : font.width(desc) > 177 ? desc : null;
        }
        if (open) {
            g.pose().translate(0, 0, 450);
            int n = Math.min(OPTIONS, choices.size());
            box(g, 8, 63, 238, n * 14 + 4, 0xff2b2b3d);
            int hovered = optionAt(x, y);
            for (int i = 0; i < n; i++) {
                int index = firstChoice + i, sy = 65 + 14 * i;
                String desc = label(choices.get(index));
                if (hovered == index || choice == index)
                    g.fill(10, sy, 241, sy + 14, hovered == index ? 0xff626987 : 0xff494b68);
                if (choice == index) g.drawString(font, "▶", 12, sy + 3, 0xfface9ff, false);
                g.drawString(
                        font,
                        clipped(desc, 213),
                        23,
                        sy + 3,
                        choice == index ? 0xfface9ff : 0xfff2f2fa,
                        false);
                if (hovered == index && font.width(desc) > 213) tip = desc;
            }
            if (maxChoice() > 0) {
                int h = Math.max(6, n * 14 * n / choices.size()),
                        sy = 65 + firstChoice * (n * 14 - h) / maxChoice();
                g.fill(242, sy, 245, sy + h, 0xfface9ff);
            }
        }
        g.pose().popPose();
        if (tip != null)
            g.renderComponentTooltip(
                    font,
                    Arrays.stream(tip.split("\n"))
                            .map(t -> (Component) Component.literal(t))
                            .toList(),
                    mx,
                    my);
    }

    boolean open() {
        return open;
    }
}
