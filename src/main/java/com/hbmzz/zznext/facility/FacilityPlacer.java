/*
 * ZZ-NEXT — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zznext.facility;

import com.hbmzz.zznext.HbmzzZzNext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/**
 * FacilityPlacer — 把 {@link CoreFacilityLayout} 落到 26.3 世界（服务端侧）。
 *
 * <p>按相对坐标 + 原点逐格 setBlock；方块身份用 {@code namespace:path}
 * 从 {@link BuiltInRegistries#BLOCK} 解析（NNM/NTM 26.3 与本项目注册在同一
 * 注册表），不 import NTM 的 Java 类——保持转接层与 NTM 实现零耦合。
 *
 * <p><b>缺方块大声失败</b>：NTM 未装或方块 ID 拼错时抛
 * {@link IllegalStateException} 并点名 ID，不静默跳过、不替换成石头。
 * 朝向只在目标方块确实有 {@link BlockStateProperties#FACING} 属性时设置；
 * 没有该属性却要求朝向同样大声失败（说明布局错了，不是方块错了）。
 *
 * <p>THIN ON PURPOSE：只写方块，不建方块实体、不灌燃料、不触碰会话状态
 * （会话真相源在 zz-core GameSession）。设施是场景，不是逻辑。
 */
public final class FacilityPlacer {

    private FacilityPlacer() {
    }

    /** 放置核心区完整布局，返回成功放置的格数。 */
    public static int place(Level level, BlockPos origin, List<FacilityBlock> layout) {
        if (level == null || origin == null || layout == null) {
            throw new IllegalArgumentException("level, origin and layout must not be null");
        }
        CoreFacilityLayout.validate(layout);
        int placed = 0;
        for (FacilityBlock b : layout) {
            Identifier id = Identifier.fromNamespaceAndPath(b.namespace(), b.path());
            Block block = BuiltInRegistries.BLOCK.getOptional(id)
                    .orElseThrow(() -> new IllegalStateException(
                            "ZZ-NEXT facility: block not registered (is NTM installed?): " + b.id()));
            BlockState state = block.defaultBlockState();
            if (b.facing() != null) {
                if (!state.hasProperty(BlockStateProperties.FACING)) {
                    throw new IllegalStateException("ZZ-NEXT facility: " + b.id()
                            + " has no FACING property but layout requires " + b.facing());
                }
                state = state.setValue(BlockStateProperties.FACING,
                        Direction.valueOf(b.facing()));
            }
            BlockPos pos = origin.offset(b.dx(), b.dy(), b.dz());
            level.setBlock(pos, state, Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS,
                    Block.UPDATE_LIMIT);
            placed++;
        }
        HbmzzZzNext.LOGGER.info("ZZ-NEXT facility placed {} blocks at origin {}", placed, origin);
        return placed;
    }

    /** 放置核心区布局（默认取 {@link CoreFacilityLayout#core()}）。 */
    public static int placeCore(Level level, BlockPos origin) {
        return place(level, origin, CoreFacilityLayout.core());
    }
}
