/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zznext.HbmzzZzNext;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/**
 * ZzTerminalRegistry — 终端内容的注册入口（26.3 NeoForge 口径）。
 *
 * <p>照 HBMZZ-NEXT 的 HbmzzRegistry 范本：全部 DeferredRegister 从这里出，
 * 入口 modBus 一次性注册。终端只有一个方块（zz_terminal）+ 它的物品 +
 * 一个方块实体类型（占位，见 {@link ZzTerminalBlockEntity}）。
 *
 * <p>方块是客户端的（@OnlyIn(Dist.CLIENT)），但注册走 modBus（无 dist
 * 参数）——26.3 的 NeoForge 注册在 mod 总线，加载器自动处理客户端/服务端
 * 侧的可见性，与 1.12.2 的 ClientRegistration 不同。
 */
public final class ZzTerminalRegistry {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(HbmzzZzNext.MODID);
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(HbmzzZzNext.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HbmzzZzNext.MODID);

    /** 终端方块（右键开界面的"电脑"）。 */
    public static final DeferredBlock<ZzTerminalBlock> TERMINAL = BLOCKS.registerBlock(
            "zz_terminal",
            ZzTerminalBlock::new,
            props -> props
                    .strength(2.0F, 10.0F)
                    .noLootTable());

    /** 终端方块的掉落物品（创造栏/掉落用）。 */
    public static final DeferredItem<net.minecraft.world.item.BlockItem> TERMINAL_ITEM =
            ITEMS.registerSimpleBlockItem(TERMINAL);

    /**
     * 终端方块实体类型（占位：数据在 zz-core 会话，BE 不存状态）。
     * 26.3 的 BlockEntitySupplier 是 (pos, state) 二参形状（type 由注册表
     * 注入），工厂用 {@link #terminalBlockEntity} 延迟取 type 补全构造。
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ZzTerminalBlockEntity>> TERMINAL_BE =
            BLOCK_ENTITIES.register("zz_terminal",
                    ZzTerminalRegistry::terminalBlockEntity);

    /** BE 工厂：注册表注入 type 时再取（避开静态初始化自引用）。 */
    private static BlockEntityType<ZzTerminalBlockEntity> terminalBlockEntity() {
        return new BlockEntityType<>((pos, state) -> new ZzTerminalBlockEntity(
                (BlockEntityType<?>) TERMINAL_BE.get(), pos, state), Set.of(TERMINAL.get()));
    }

    private ZzTerminalRegistry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}