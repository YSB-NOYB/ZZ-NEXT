/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * ZzTerminalBlockEntity — 终端方块实体（占位）。
 *
 * <p>为什么存在：26.3 的方块要注册 BlockEntityType 才能进创造栏与正常放置，
 * 但本 mod 的会话状态全在 zz-core（GameSession），方块实体不存任何状态——
 * 它只是注册表里的一个条目，让方块成为"合法内容"。
 *
 * <p>无数据：不覆写 loadAdditional/saveAdditional（没有可序列化的字段），
 * 拆除走默认。等未来需要方块侧持久状态（如每个终端的独立会话绑定）再补。
 *
 * <p>THIN ON PURPOSE：界面绑定在方块/useWithoutItem 路径，本类不参与。
 */
@OnlyIn(Dist.CLIENT)
public class ZzTerminalBlockEntity extends BlockEntity {

    public ZzTerminalBlockEntity(BlockEntityType<?> type, BlockPos worldPosition,
                                 BlockState blockState) {
        super(type, worldPosition, blockState);
    }
}