// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories.mixin;

import appeng.client.gui.me.common.*;
import appeng.client.gui.style.*;
import appeng.client.gui.widgets.Scrollbar;

import alksur.aecategories.Grouping;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = MEStorageScreen.class, remap = false)
abstract class ScreenMixin {
    @Shadow @Final protected Repo repo;
    @Shadow @Final private TerminalStyle style;
    @Shadow @Final private Scrollbar scrollbar;
    @Shadow private int rows;

    @Shadow
    private void updateScrollbar() {
        throw new AssertionError();
    }

    @Redirect(
            method = "updateScrollbar",
            at = @At(value = "INVOKE", target = "Lappeng/client/gui/me/common/Repo;size()I"))
    private int aecategories$size(Repo source) {
        var g = Grouping.of(source);
        return g.active() ? g.size() : source.size();
    }

    @Unique
    private int aecategories$first() {
        return scrollbar.getCurrentScroll() - (repo.hasPinnedRow() ? 1 : 0);
    }

    @Inject(method = "drawFG", at = @At("HEAD"))
    private void aecategories$draw(
            GuiGraphics gfx, int ox, int oy, int mx, int my, CallbackInfo ci) {
        var g = Grouping.of(repo);
        if (!g.active() || !repo.isEnabled()) return;
        var screen = (MEStorageScreen<?>) (Object) this;
        var palette = screen.getStyle();
        int line = palette.getColor(PaletteColor.MUTED_TEXT_COLOR).toARGB();
        int ink = palette.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB();
        var font = Minecraft.getInstance().font;
        for (int r = repo.hasPinnedRow() ? 1 : 0; r < rows; r++) {
            String name = g.title(aecategories$first() + r);
            if (name == null) continue;
            var pos = style.getSlotPos(r, 0);
            int x = pos.getX() - 1, y = pos.getY() - 1, w = style.getSlotsPerRow() * 18;
            gfx.fill(x, y, x + w, y + 18, 0xffcbcbd4);
            String text = font.plainSubstrByWidth(name, w - 18);
            gfx.drawString(font, text, x + 3, y + 5, ink, false);
            gfx.hLine(x + 8 + font.width(text), x + w - 3, y + 8, line);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void aecategories$toggle(
            double mx, double my, int button, CallbackInfoReturnable<Boolean> ci) {
        var g = Grouping.of(repo);
        if (!g.active() || !repo.isEnabled()) return;
        var screen = (MEStorageScreen<?>) (Object) this;
        var pos = style.getSlotPos(0, 0);
        double x = mx - screen.getGuiLeft() - pos.getX() + 1,
                y = my - screen.getGuiTop() - pos.getY() + 1;
        if (x < 0 || x >= style.getSlotsPerRow() * 18 || y < 0 || y >= rows * 18) return;
        int row = (int) y / 18;
        if (row == 0 && repo.hasPinnedRow()) return;
        int index = aecategories$first() + row;
        if (g.title(index) != null) {
            if (button == 0) {
                g.toggle(index);
                updateScrollbar();
            }
            ci.setReturnValue(true);
        }
    }
}
