// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories.mixin;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import appeng.client.gui.widgets.IScrollSource;
import appeng.client.gui.widgets.ISortSource;
import appeng.menu.me.common.GridInventoryEntry;

import alksur.aecategories.Grouping;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.ArrayList;

@Mixin(value = Repo.class, remap = false)
abstract class RepoMixin implements Grouping.Access {
    @Shadow @Final private ArrayList<GridInventoryEntry> view;
    @Shadow @Final private IScrollSource src;
    @Shadow @Final private ISortSource sortSrc;
    @Shadow private int rowSize;

    @Shadow
    public abstract boolean hasPinnedRow();

    @Unique private final Grouping aecategories$groups = new Grouping();

    @Override
    public Grouping aecategories$groups() {
        return aecategories$groups;
    }

    @Override
    public boolean aecategories$supported() {
        return sortSrc instanceof MEStorageScreen;
    }

    // Leave AE's sorted view intact, including its Shift/pause bookkeeping.
    @Inject(
            method = "updateView",
            at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
    private void aecategories$build(CallbackInfo ci) {
        aecategories$groups.rebuild(view, rowSize);
    }

    @Inject(
            method = "get(I)Lappeng/menu/me/common/GridInventoryEntry;",
            at = @At("HEAD"),
            cancellable = true)
    private void aecategories$get(int index, CallbackInfoReturnable<GridInventoryEntry> ci) {
        if (!aecategories$groups.active() || !aecategories$supported()) return;
        int local = index - (hasPinnedRow() ? rowSize : 0);
        if (local >= 0)
            ci.setReturnValue(aecategories$groups.get(local + src.getCurrentScroll() * rowSize));
    }
}
