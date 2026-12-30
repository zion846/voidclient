package dev.voidclient.game;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BedBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds beds through the block entities of loaded chunks, so the cost follows the number of
 * block entities and not the number of blocks in range.
 */
public final class BedTracker {
    private static final double BED_HEIGHT = 0.5625;
    private static final int SCAN_EVERY_TICKS = 10;
    private static final int MAX_BEDS = 256;

    private static List<Bed> beds = List.of();
    private static int cooldown;

    private BedTracker() {
    }

    public static List<Bed> beds() {
        return beds;
    }

    public static void clear() {
        beds = List.of();
        cooldown = 0;
    }

    public static void tick(MinecraftClient client, int radius) {
        if (cooldown-- > 0) return;
        cooldown = SCAN_EVERY_TICKS;
        List<Bed> found = new ArrayList<>();
        BlockPos origin = client.player.getBlockPos();
        int chunkRadius = (radius >> 4) + 1;
        int centerX = origin.getX() >> 4;
        int centerZ = origin.getZ() >> 4;
        for (int x = centerX - chunkRadius; x <= centerX + chunkRadius; x++) {
            for (int z = centerZ - chunkRadius; z <= centerZ + chunkRadius; z++) {
                WorldChunk chunk = client.world.getChunkManager().getWorldChunk(x, z, false);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof BedBlockEntity) || found.size() >= MAX_BEDS) continue;
                    if (entity.getPos().getSquaredDistance(origin) > (double) radius * radius) continue;
                    Bed bed = read(client, entity.getPos());
                    if (bed != null) found.add(bed);
                }
            }
        }
        beds = List.copyOf(found);
    }

    /** Re-reads the live block state; null if this is not the head half of a bed any more. */
    public static Bed read(MinecraftClient client, BlockPos head) {
        BlockState state = client.world.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || state.get(BedBlock.PART) != BedPart.HEAD) return null;
        BlockPos foot = head.offset(BedBlock.getOppositePartDirection(state));
        Box box = new Box(
                Math.min(head.getX(), foot.getX()), head.getY(), Math.min(head.getZ(), foot.getZ()),
                Math.max(head.getX(), foot.getX()) + 1, head.getY() + BED_HEIGHT, Math.max(head.getZ(), foot.getZ()) + 1);
        return new Bed(head.toImmutable(), foot.toImmutable(), box);
    }
}
