// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import static alksur.aecategories.Categories.tr;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class Editor extends AbstractContainerScreen<FilterMenu> {
    int left() {
        return x;
    }

    int top() {
        return y;
    }

    private boolean exact;
    private final List<ItemStack> ghosts = new ArrayList<>();

    private final InteractionHand hand;
    private final boolean attribute;
    private final List<String> selected;
    private final AttributePanel panel;
    private int mode, x, y;
    private String name;
    private EditBox input;
    private Button save;

    Editor(FilterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);

        imageHeight = 222;
        ItemStack stack = menu.filter;
        this.hand = menu.hand;
        attribute = stack.is(Categories.ATTRIBUTE.get());
        Rule rule = Rule.read(stack);
        selected = new ArrayList<>(rule.entries());
        mode = rule.mode();
        exact = rule.exact();
        name = rule.name();
        imageWidth = attribute ? 254 : 290;
        panel = attribute ? new AttributePanel(selected) : null;
    }

    private Button button(int dx, int dy, int w, Component text, Button.OnPress action) {
        return addRenderableWidget(
                Button.builder(text, action).bounds(x + dx, y + dy, w, 17).build());
    }

    @Override
    protected void init() {
        super.init();
        x = leftPos;
        y = topPos;
        input =
                addRenderableWidget(
                        new EditBox(font, x + 10, y + 22, attribute ? 142 : 160, 16, tr("name")));
        input.setMaxLength(20);
        input.setHint(tr("name"));
        input.setValue(name);
        input.setResponder(s -> name = s);
        button(
                attribute ? 156 : 176,
                22,
                attribute ? 90 : 104,
                tr("mode" + mode),
                b -> {
                    mode = (mode + 1) % (attribute ? 3 : 2);
                    b.setMessage(tr("mode" + mode));
                });
        if (!attribute)
            button(
                    62,
                    102,
                    166,
                    tr(exact ? "exact" : "loose"),
                    b -> {
                        exact = !exact;
                        b.setMessage(tr(exact ? "exact" : "loose"));
                    });
        button(
                6,
                196,
                attribute ? 36 : 52,
                tr("clear"),
                b -> {
                    selected.clear();
                    refresh();
                });
        save =
                button(
                        attribute ? 212 : 232,
                        196,
                        attribute ? 36 : 52,
                        tr("save"),
                        b -> {
                            if (!new Rule(name, mode, selected).fits()) return;
                            PacketDistributor.sendToServer(
                                    new Edit(
                                            hand,
                                            attribute,
                                            new Rule(
                                                    name.strip(),
                                                    mode,
                                                    List.copyOf(selected),
                                                    exact)));
                            onClose();
                        });
        refresh();
    }

    private void refresh() {
        if (!attribute) {
            ghosts.clear();
            for (String s : selected) ghosts.add(Rule.sample(s, minecraft.level));
        }
    }

    int editorWidth() {
        return imageWidth;
    }

    int dropX() {
        return x + (attribute ? 8 : 10);
    }

    int dropY() {
        return y + (attribute ? 42 : 43);
    }

    int dropWidth() {
        return attribute ? 157 : 270;
    }

    int dropHeight() {
        return attribute ? 20 : 76;
    }

    void sample(ItemStack stack) {
        if (stack.isEmpty()) return;
        if (attribute) {
            panel.sample(stack);
        } else {
            var sample = stack.copyWithCount(1);
            if (FilterBudget.stored(sample, minecraft.level.registryAccess()) < 0) {
                minecraft.player.displayClientMessage(tr("card_limit"), true);
                return;
            }
            String id = "=" + sample.save(minecraft.level.registryAccess());
            if (!selected.remove(id) && selected.size() < Rule.MAX) selected.add(id);
        }

        refresh();
    }

    private int ghost(int mx, int my) {
        int a = mx - x - 64, b = my - y - 45;
        return !attribute && a >= 0 && a < 162 && b >= 0 && b < 54 ? a / 18 + 9 * (b / 18) : -1;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        return attribute && panel.scroll((int) mx - x, (int) my - y, dy);
    }

    private int slot(int mx, int my) {
        int col = mx - x - (imageWidth - 162) / 2, row = my - y - 144;
        return col >= 0 && col < 162 && row >= 0 && row < 72 ? (row / 18) * 9 + col / 18 : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (attribute && panel.click((int) mx - x, (int) my - y, button)) {
            setFocused(null);
            return true;
        }
        int ghost = ghost((int) mx, (int) my);
        if (ghost >= 0 && ghost < selected.size()) {
            selected.remove(ghost);
            refresh();
            return true;
        }
        int i = slot((int) mx, (int) my);
        if (i >= 0 && i < 36) {
            setFocused(null);
            sample(minecraft.player.getInventory().getItem((i + 9) % 36));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    public boolean keyPressed(int key, int scan, int flags) {
        if (attribute && panel.key(key)) return true;
        if (input.isFocused() && key != 256) {
            input.keyPressed(key, scan, flags);
            return true;
        }
        return super.keyPressed(key, scan, flags);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        boolean fits = new Rule(name, mode, selected).fits();
        save.active = !name.isBlank() && fits;

        g.fill(x - 2, y - 2, x + imageWidth + 2, y + 224, 0xff413f54);
        g.fill(x, y, x + imageWidth, y + 222, 0xffcbcbd4);
        g.fill(x, y, x + imageWidth, y + 1, 0xfff2f2f2);
        if (attribute) {
            g.fill(x, y + 1, x + imageWidth, y + 17, 0xffb5b8ce);
            g.hLine(x, x + imageWidth - 1, y + 17, 0xff878fa5);
            g.drawString(
                    font,
                    title,
                    x + imageWidth / 2 - font.width(title) / 2,
                    y + 5,
                    0xff413f54,
                    false);
            if (!fits) g.drawString(font, tr("large"), x + 195, y + 5, 0xff953338, false);
            return;
        }
        g.drawString(font, title, x + 10, y + 8, 0xff413f54, false);
        g.drawString(
                font,
                fits ? selected.size() + "/27" : tr("large").getString(),
                x + 195,
                y + 8,
                0xff413f54,
                false);
        var hint = tr("pick");
        g.drawString(font, hint, x + 143 - font.width(hint) / 2, y + 124, 0xff413f54, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (!attribute) {
            for (int i = 0; i < 27; i++) {
                int sx = x + 64 + i % 9 * 18, sy = y + 45 + i / 9 * 18;
                g.fill(sx, sy, sx + 17, sy + 17, 0xff878fa5);
                if (i < ghosts.size()) g.renderItem(ghosts.get(i), sx + 1, sy + 1);
            }
            int idx = ghost(mx, my);
            if (idx >= 0 && idx < ghosts.size()) g.renderTooltip(font, ghosts.get(idx), mx, my);
        }
        int hovered = slot(mx, my);
        for (int i = 0; i < 36; i++) {
            int sx = x + (imageWidth - 162) / 2 + i % 9 * 18, sy = y + 144 + i / 9 * 18;
            g.fill(sx, sy, sx + 17, sy + 17, hovered == i ? 0xfface9ff : 0xffaaaec1);
            g.renderItem(minecraft.player.getInventory().getItem((i + 9) % 36), sx + 1, sy + 1);
        }
        if (attribute) panel.draw(g, x, y, mx, my);
        if (hovered >= 0 && hovered < 36 && (!attribute || !panel.open())) {
            var stack = minecraft.player.getInventory().getItem((hovered + 9) % 36);
            if (!stack.isEmpty()) g.renderTooltip(font, stack, mx, my);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
