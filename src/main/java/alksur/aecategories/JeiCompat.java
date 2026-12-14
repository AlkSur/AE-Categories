// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import mezz.jei.api.*;
import mezz.jei.api.gui.handlers.*;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

@JeiPlugin
public class JeiCompat implements IModPlugin {
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(Categories.ID, "filters");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration reg) {
        reg.addGhostIngredientHandler(
                Editor.class,
                new IGhostIngredientHandler<Editor>() {
                    public <I> List<Target<I>> getTargetsTyped(
                            Editor screen, ITypedIngredient<I> ingredient, boolean start) {
                        if (ingredient.getItemStack().isEmpty()) return List.of();
                        return List.of(
                                new Target<I>() {
                                    public Rect2i getArea() {
                                        return new Rect2i(
                                                screen.dropX(),
                                                screen.dropY(),
                                                screen.dropWidth(),
                                                screen.dropHeight());
                                    }

                                    public void accept(I value) {
                                        screen.sample(ingredient.getItemStack().orElseThrow());
                                    }
                                });
                    }

                    public void onComplete() {}
                });
    }
}
