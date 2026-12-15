package com.qingning.aura_recovery.kiln;

import net.minecraft.block.Block;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/**
 * 3×3×3 宋式馒头瓷窑成窑后，各部位窑砖的贴合碰撞箱形态：
 * 让圆拱窑顶、窑门拱券与底座的物理轮廓与整体 3D 建模精准一致。
 */
public enum KilnPartShape implements StringIdentifiable {
    FULL("full", VoxelShapes.fullCube()),
    /** 窑顶四边收弧（高 12/16） */
    DOME_EDGE("dome_edge", Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 12.0, 16.0)),
    /** 窑顶四角收弧（高 8/16，内缩圆润） */
    DOME_CORNER("dome_corner", Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 8.0, 14.0)),
    /** 窑门正上方拱券门眉 */
    DOOR_ARCH("door_arch", Block.createCuboidShape(0.0, 2.0, 0.0, 16.0, 16.0, 16.0));

    private final String id;
    private final VoxelShape shape;

    KilnPartShape(String id, VoxelShape shape) {
        this.id = id;
        this.shape = shape;
    }

    public VoxelShape shape() {
        return this.shape;
    }

    @Override
    public String asString() {
        return this.id;
    }
}
