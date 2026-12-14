// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import dev.emi.emi.api.*;
import dev.emi.emi.api.widget.Bounds;

@EmiEntrypoint
public class EmiCompat implements EmiPlugin {
    public void register(EmiRegistry registry) {
        registry.addScreenBoundsProvider(
                Editor.class, e -> new Bounds(e.left(), e.top(), e.editorWidth(), 222));
        registry.addDragDropHandler(
                Editor.class,
                (e, ingredient, x, y) -> {
                    if (x < e.dropX()
                            || x >= e.dropX() + e.dropWidth()
                            || y < e.dropY()
                            || y >= e.dropY() + e.dropHeight()) return false;
                    for (var stack : ingredient.getEmiStacks())
                        if (!stack.getItemStack().isEmpty()) {
                            e.sample(stack.getItemStack());
                            return true;
                        }
                    return false;
                });
    }
}
