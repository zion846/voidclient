package dev.voidclient.game;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public record Bed(BlockPos head, BlockPos foot, Box box) {
}
