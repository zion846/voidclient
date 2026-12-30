package dev.voidclient.module.world;

import dev.voidclient.game.ActionLock;
import dev.voidclient.game.Bed;
import dev.voidclient.game.BedTracker;
import dev.voidclient.game.BlockMiner;
import dev.voidclient.game.Game;
import dev.voidclient.game.HotbarSwap;
import dev.voidclient.math.Geometry;
import dev.voidclient.math.Rotations;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.module.render.Boxes;
import dev.voidclient.setting.BoolSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Only ever breaks a block the player's eyes can actually see: the bed, or whatever covers it. */
public final class BedBreakerModule extends Module {
    private static final int STUCK_TICKS = 300;
    private static final int BLACKLIST_TICKS = 200;
    private static final int MAX_REBREAKS = 3;

    private final ModeSetting trigger = add(new ModeSetting("Trigger", "Looking At", "Looking At", "Auto"));
    private final NumberSetting range = add(new NumberSetting("Range", 4.5, 2, 6, 0.1));
    private final BoolSetting breakCover = add(new BoolSetting("Break Covering Blocks", true));
    private final BoolSetting autoTool = add(new BoolSetting("Auto Tool", true));
    private final ModeSetting rotation = add(new ModeSetting("Rotation", "Smooth", "Off", "Smooth", "Snap"));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed", 40, 5, 90, 1));
    private final BoolSetting highlight = add(new BoolSetting("Highlight Block", true));
    private final ColorSetting color = add(new ColorSetting("Highlight Color", 0xFBBF24));

    private final HotbarSwap swap = new HotbarSwap();
    private final Map<BlockPos, Integer> blacklist = new HashMap<>();
    private final Map<BlockPos, Integer> breaks = new HashMap<>();
    private BlockPos mining;
    private int miningTicks;
    private int age;

    public BedBreakerModule() {
        super("bed_breaker", "Bed Breaker", Category.WORLD);
        turnSpeed.showWhen(() -> rotation.is("Smooth"));
    }

    private record Candidate(BlockPos pos, Direction side, Vec3d point, boolean isBed, float speed) {
    }

    @Override
    protected void onDisable(MinecraftClient client) {
        release(client);
        blacklist.clear();
        breaks.clear();
    }

    @Override
    public void onWorldChange() {
        mining = null;
        swap.forget();
        blacklist.clear();
        breaks.clear();
    }

    private void release(MinecraftClient client) {
        BlockMiner.stop(client);
        swap.restore(client);
        mining = null;
        miningTicks = 0;
    }

    @Override
    public void onTick(MinecraftClient client) {
        age++;
        blacklist.values().removeIf(until -> until <= age);
        if (age % (BLACKLIST_TICKS * 3) == 0) breaks.clear();
        // A refused break (own bed, protected map) vanishes client side and then comes back.
        // Counting how often the same position gets broken catches that loop.
        if (mining != null && client.world.getBlockState(mining).isAir()) {
            if (breaks.merge(mining, 1, Integer::sum) >= MAX_REBREAKS) {
                blacklist.put(mining, age + BLACKLIST_TICKS);
                breaks.remove(mining);
            }
            release(client);
        }
        if (!Game.canAct(client) || client.options.attackKey.isPressed() || client.player.isUsingItem()
                || !ActionLock.isFree()) {
            release(client);
            return;
        }
        Candidate choice = choose(client, candidates(client));
        if (choice == null) {
            release(client);
            return;
        }
        ActionLock.claim();
        ClientPlayerEntity player = client.player;
        if (!choice.pos().equals(mining)) {
            BlockMiner.stop(client);
            mining = choice.pos();
            miningTicks = 0;
        }
        if (autoTool.on()) swap.select(client, bestTool(player, client.world.getBlockState(mining)));
        if (!rotation.is("Off") && trigger.is("Auto")) {
            Rotations.Rotation goal = Game.rotationTo(player, choice.point());
            Game.rotate(player, goal, rotation.get(), turnSpeed.f());
            if (Rotations.angleBetween(player.getYaw(), player.getPitch(), goal) > 10.0F) return;
        }
        BlockMiner.mine(client, mining, choice.side());
        // no progress after a long time: leave it alone for a while
        if (++miningTicks > STUCK_TICKS) {
            blacklist.put(mining, age + BLACKLIST_TICKS);
            release(client);
        }
    }

    private List<Candidate> candidates(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        Vec3d eye = player.getEyePos();
        double reach = Math.min(range.get(), player.getBlockInteractionRange());
        List<Candidate> found = new ArrayList<>();
        for (Bed cached : BedTracker.beds()) {
            Box box = cached.box();
            if (Geometry.distanceToBox(eye.x, eye.y, eye.z, box.minX, box.minY, box.minZ,
                    box.maxX, box.maxY, box.maxZ) > reach) {
                continue;
            }
            Bed bed = BedTracker.read(client, cached.head());
            if (bed == null) continue;
            for (BlockPos half : List.of(bed.head(), bed.foot())) {
                Vec3d aim = new Vec3d(half.getX() + 0.5, half.getY() + 0.3, half.getZ() + 0.5);
                BlockHitResult hit = client.world.raycast(new RaycastContext(eye, aim,
                        RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
                if (hit.getType() != HitResult.Type.BLOCK) continue;
                BlockPos pos = hit.getBlockPos();
                if (blacklist.containsKey(pos) || eye.distanceTo(hit.getPos()) > reach) continue;
                BlockState state = client.world.getBlockState(pos);
                boolean isBed = state.getBlock() instanceof BedBlock;
                if (!isBed && (!breakCover.on() || state.getHardness(client.world, pos) < 0)) continue;
                float speed = state.calcBlockBreakingDelta(player, client.world, pos);
                found.add(new Candidate(pos.toImmutable(), hit.getSide(), hit.getPos(), isBed, speed));
            }
        }
        return found;
    }

    private Candidate choose(MinecraftClient client, List<Candidate> found) {
        if (trigger.is("Looking At")) {
            if (!(client.crosshairTarget instanceof BlockHitResult look) || look.getType() != HitResult.Type.BLOCK) {
                return null;
            }
            for (Candidate candidate : found) {
                if (candidate.pos().equals(look.getBlockPos())) {
                    return new Candidate(candidate.pos(), look.getSide(), look.getPos(), candidate.isBed(), candidate.speed());
                }
            }
            return null;
        }
        // stay on the same block, otherwise progress resets every time two choices swap places
        for (Candidate candidate : found) {
            if (candidate.pos().equals(mining)) return candidate;
        }
        Vec3d eye = client.player.getEyePos();
        return found.stream()
                .min(Comparator.<Candidate, Boolean>comparing(c -> !c.isBed())
                        .thenComparing(c -> -c.speed())
                        .thenComparingDouble(c -> eye.squaredDistanceTo(c.point())))
                .orElse(null);
    }

    /** Fastest hotbar slot for the block, or the current one when nothing beats it. */
    private static int bestTool(ClientPlayerEntity player, BlockState state) {
        int best = player.getInventory().getSelectedSlot();
        float bestSpeed = player.getInventory().getStack(best).getMiningSpeedMultiplier(state);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) {
                best = slot;
                bestSpeed = speed;
            }
        }
        return best;
    }

    @Override
    public void onWorldRender(MinecraftClient client, float tickProgress) {
        if (highlight.on() && mining != null) Boxes.draw(new Box(mining), color, 0.3F, 2.0F);
    }
}
