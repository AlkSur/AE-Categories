// SPDX-FileCopyrightText: 2026 AlkSur
// SPDX-License-Identifier: GPL-3.0-only

package alksur.aecategories;

import appeng.api.AECapabilities;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

import java.util.function.Supplier;

@Mod(Categories.ID)
public class Categories {
    static final String ID = "aecategories";
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    static final DeferredBlock<TerminalBlock> BLOCK =
            BLOCKS.register("terminal", TerminalBlock::new);
    static final DeferredItem<BlockItem> TERMINAL = ITEMS.registerSimpleBlockItem(BLOCK);
    static final DeferredItem<Card> LIST = ITEMS.register("list_filter", Card::new);
    static final DeferredItem<Card> ATTRIBUTE = ITEMS.register("attribute_filter", Card::new);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    static {
        TABS.register(
                "main",
                () ->
                        CreativeModeTab.builder()
                                .title(Component.translatable("itemGroup.aecategories.main"))
                                .icon(() -> TERMINAL.get().getDefaultInstance())
                                .displayItems(
                                        (params, output) -> {
                                            output.accept(TERMINAL.get());
                                            output.accept(LIST.get());
                                            output.accept(ATTRIBUTE.get());
                                        })
                                .build());
    }

    static final Supplier<BlockEntityType<Terminal>> TYPE =
            TYPES.register(
                    "terminal",
                    () -> BlockEntityType.Builder.of(Terminal::new, BLOCK.get()).build(null));
    static final Supplier<MenuType<Management>> MENU =
            MENUS.register(
                    "terminal",
                    () ->
                            net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
                                    (id, inv, buf) -> new Management(id, inv, null)));

    static final Supplier<MenuType<FilterMenu>> EDITOR =
            MENUS.register(
                    "filter",
                    () ->
                            net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
                                    (id, inv, buf) ->
                                            new FilterMenu(
                                                    id,
                                                    inv,
                                                    buf.readEnum(
                                                            net.minecraft.world.InteractionHand
                                                                    .class))));

    public Categories(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(
                (RegisterCapabilitiesEvent e) ->
                        e.registerBlockEntity(
                                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                                TYPE.get(),
                                (be, ctx) -> be));
        bus.addListener(
                (RegisterPayloadHandlersEvent e) ->
                        e.registrar("2")
                                .playToServer(Edit.TYPE, Edit.CODEC, Edit::handle)
                                .playToServer(
                                        Management.Action.TYPE,
                                        Management.Action.CODEC,
                                        Management.Action::handle)
                                .playToClient(
                                        Sync.TYPE, Sync.CODEC, (msg, ctx) -> Client.receive(msg)));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Sync::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Sync::close);
        TABS.register(bus);
    }

    static Component tr(String key, Object... args) {
        return Component.translatable("gui.aecategories." + key, args);
    }
}
