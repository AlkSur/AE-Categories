// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import static alksur.aecategories.Categories.tr;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

class ManagementScreen extends AbstractContainerScreen<Management> {
    private final EditBox[] names = new EditBox[Management.PAGE];
    private final Button[][] controls = new Button[Management.PAGE][4];
    private Button mode;

    ManagementScreen(Management menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 244;
        imageHeight = 214;
    }

    private Button button(int x, int y, int width, String text, Button.OnPress onPress) {
        return addRenderableWidget(
                Button.builder(Component.literal(text), onPress)
                        .bounds(leftPos + x, topPos + y, width, 16)
                        .build());
    }

    private void send(int index, int action, String value) {
        PacketDistributor.sendToServer(
                new Management.Action(menu.containerId, menu.revision, index, action, value));
    }

    @Override
    protected void init() {
        super.init();
        mode = button(136, 5, 101, "", b -> send(0, 1, ""));
        for (int i = 0; i < names.length; i++) {
            int row = i, y = 26 + i * 19;
            var name =
                    names[i] =
                            addRenderableWidget(
                                    new EditBox(
                                            font, leftPos + 29, topPos + y, 112, 16, tr("name")));
            name.setMaxLength(32);
            String[] labels = {"✓", "↑", "↓", "×"};
            int[] actions = {5, 2, 3, 4};
            for (int j = 0; j < 4; j++) {
                int action = actions[j];
                controls[i][j] =
                        button(
                                145 + j * 18,
                                y,
                                18,
                                labels[j],
                                b -> send(menu.offset + row, action, name.getValue()));
                controls[i][j].setTooltip(Tooltip.create(tr("action" + action)));
            }
        }
        button(221, 26, 16, "▲", b -> send(menu.offset - 1, 0, ""));
        button(221, 102, 16, "▼", b -> send(menu.offset + 1, 0, ""));
        refresh();
    }

    void refresh() {
        if (mode == null) return;
        mode.setMessage(tr(menu.multiple ? "multi" : "first"));
        for (int i = 0; i < names.length; i++) {
            boolean show = i < menu.page.size();
            names[i].setVisible(show);
            if (show) names[i].setValue(menu.page.get(i).name());
            for (var b : controls[i]) b.visible = show;
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0) send(menu.offset - (int) Math.signum(dy), 0, "");
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int flags) {
        for (int i = 0; i < names.length; i++)
            if (names[i].isFocused() && names[i].isVisible() && key != 256) {
                if (key == 257 || key == 335) send(menu.offset + i, 5, names[i].getValue());
                else names[i].keyPressed(key, scan, flags);
                return true;
            }
        return super.keyPressed(key, scan, flags);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + 244, y + 214, 0xff413f54);
        g.fill(x + 2, y + 2, x + 242, y + 212, 0xffcbcbd4);
        g.drawString(font, title, x + 7, y + 9, 0xff413f54, false);
        for (int i = 0; i < menu.page.size(); i++)
            g.renderItem(menu.page.get(i).stack(), x + 8, y + 26 + i * 19);
        g.drawString(font, tr("install"), x + 8, y + 123, 0xff413f54, false);
        String count =
                (menu.count == 0 ? 0 : menu.offset + 1)
                        + "–"
                        + (menu.offset + menu.page.size())
                        + "/"
                        + menu.count;
        g.drawString(font, count, x + 236 - font.width(count), y + 123, 0xff413f54, false);
        for (var slot : menu.slots)
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 16, y + slot.y + 16, 0xffaaaec1);
    }

    @Override
    public void render(GuiGraphics g, int x, int y, float partial) {
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        int row = (y - topPos - 26) / 19;
        if (x >= leftPos + 8 && x < leftPos + 25 && y >= topPos + 26 && row < menu.page.size())
            g.renderTooltip(font, menu.page.get(row).stack(), x, y);
    }
}
