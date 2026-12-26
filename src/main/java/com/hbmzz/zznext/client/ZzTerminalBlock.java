/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.client;

import com.hbmzz.zznext.HbmzzZzNext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * ZzTerminalBlock — 终端方块（右键开界面的"电脑"）。
 *
 * <p>职责边界：方块只是"入口"。右键 → 开 {@link TerminalScreen}（客户端
 * 直接开屏，单机会话口径——无网络包；会话在 {@link TerminalRuntime}，
 * 客户端启动时接线一次，方块与界面共享同一份）。
 *
 * <p>会话未就绪（配置缺失等导致运行时没起来）时如实 FAIL + 日志——
 * 不静默、不假装有会话。状态与模型（掉落/光照/碰撞）归建筑侧，本类
 * 只保证"能右键、能开界面"。
 *
 * <p>THIN ON PURPOSE：界面与开场动画在 client 包其余类，本类不画任何东西。
 */
@OnlyIn(Dist.CLIENT)
public class ZzTerminalBlock extends Block {

    public ZzTerminalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level,
                                               BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (level.isClientSide()) {
            if (ZzClient.terminalScreenOpen()) {
                return InteractionResult.SUCCESS;
            }
            if (ZzClient.openTerminalScreen()) {
                return InteractionResult.SUCCESS;
            }
            HbmzzZzNext.LOGGER.warn("ZZ-NEXT: terminal runtime not wired; "
                    + "right-click on terminal ignored (no session to show).");
            return InteractionResult.FAIL;
        }
        // 服务端：单机口径，界面在客户端开；服务端只确认交互被消费
        return InteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                          BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hitResult) {
        // 手持物品时同 useWithoutItem 走界面（终端不需要手持物交互）
        return useWithoutItem(state, level, pos, player, hitResult);
    }

    @Override
    public MutableComponent getName() {
        return Component.literal("终端");
    }
}