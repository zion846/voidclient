package dev.voidclient.module.world;

import dev.voidclient.game.ActionLock;
import dev.voidclient.game.Game;
import dev.voidclient.game.HotbarSwap;
import dev.voidclient.math.Rotations;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.module.render.Boxes;
import dev.voidclient.setting.BoolSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.LinkedHashSet;
import java.util.Set;

public final class ScaffoldModule extends Module {
    private static final Direction[] SUPPORT_ORDER = {
            Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP};

    private final ModeSetting direction = add(new ModeSetting("Direction", "Movement",
            "Movement", "Facing", "North", "South", "East", "West"));
    private final NumberSetting extend = add(new NumberSetting("Extend", 1, 0, 3, 1));
    private final ModeSetting rotation = add(new ModeSetting("Rotation", "Visual", "Off", "Visual", "Pitch", "Full"));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed", 45, 10, 90, 5));
    private final NumberSetting delay = add(new NumberSetting("Delay Ticks", 1, 0, 8, 1));
    private final BoolSetting autoSwitch = add(new BoolSetting("Auto Switch", true));
    private final BoolSetting keepY = add(new BoolSetting("Keep Y", false));
    private final BoolSetting tower = add(new BoolSetting("Tower With Jump", true));
    private final BoolSetting safeWalk = add(new BoolSetting("Safe Walk", true));
    private final BoolSetting thirdPerson = add(new BoolSetting("Third Person View", false));
    private final BoolSetting preview = add(new BoolSetting("Placement Preview", true));
    private final ColorSetting color = add(new ColorSetting("Preview Color", 0x22D3EE));

    private final HotbarSwap swap = new HotbarSwap();
    private Perspective previousPerspective;
    private Placement planned;
    private Integer lockedY;
    private int cooldown;

    public ScaffoldModule() {
        super("scaffold", "Scaffold", Category.WORLD);
        turnSpeed.showWhen(() -> rotation.is("Pitch") || rotation.is("Full"));
        color.showWhen(preview::on);
    }

    private record Placement(BlockPos target, BlockPos support, Direction face, Vec3d hit) {
    }

    public boolean safeWalking() {
        return isEnabled() && safeWalk.on();
    }

    @Override
    protected void onEnable(MinecraftClient client) {
        lockedY = null;
        cooldown = 0;
    }

    @Override
    protected void onDisable(MinecraftClient client) {
        swap.restore(client);
        restorePerspective(client);
        planned = null;
    }

    @Override
    public void onWorldChange() {
        swap.forget();
        planned = null;
        lockedY = null;
        restorePerspective(MinecraftClient.getInstance());
    }

    private void restorePerspective(MinecraftClient client) {
        if (previousPerspective != null) {
            client.options.setPerspective(previousPerspective);
            previousPerspective = null;
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        planned = null;
        if (thirdPerson.on()) {
            if (previousPerspective == null) {
                previousPerspective = client.options.getPerspective();
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            }
        } else {
            restorePerspective(client);
        }
        if (cooldown > 0) cooldown--;
        if (!Game.canAct(client) || !ActionLock.isFree()) return;

        ClientPlayerEntity player = client.player;
        int slot = findBlockSlot(client);
        if (slot == -1) return;

        planned = plan(client, targetY(client));
        if (planned == null) return;
        ActionLock.claim();
        swap.select(client, slot);
        if (!aim(client, planned) || cooldown > 0) return;

        BlockHitResult hit = new BlockHitResult(planned.hit(), planned.face(), planned.support(), false);
        ActionResult result = client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) {
            player.swingHand(Hand.MAIN_HAND);
            cooldown = delay.i();
        }
    }

    private int targetY(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        int below = MathHelper.floor(player.getY() - 0.01);
        if (tower.on() && client.options.jumpKey.isPressed()) {
            lockedY = null;
            return MathHelper.floor(player.getY()) - 1;
        }
        if (!keepY.on()) return below;
        if (lockedY == null || below < lockedY || (player.isOnGround() && below != lockedY)) lockedY = below;
        return lockedY;
    }

    private Vec3d heading(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        return switch (direction.get()) {
            case "North" -> new Vec3d(0, 0, -1);
            case "South" -> new Vec3d(0, 0, 1);
            case "East" -> new Vec3d(1, 0, 0);
            case "West" -> new Vec3d(-1, 0, 0);
            case "Facing" -> {
                Direction facing = player.getHorizontalFacing();
                yield new Vec3d(facing.getOffsetX(), 0, facing.getOffsetZ());
            }
            default -> {
                Vec3d velocity = player.getVelocity();
                Vec3d flat = new Vec3d(velocity.x, 0, velocity.z);
                yield flat.lengthSquared() < 0.0009 ? Vec3d.ZERO : flat.normalize();
            }
        };
    }

    /** Cell under the feet first, then cells ahead along the chosen direction. */
    private Placement plan(MinecraftClient client, int y) {
        ClientPlayerEntity player = client.player;
        Vec3d heading = heading(client);
        Set<BlockPos> cells = new LinkedHashSet<>();
        cells.add(BlockPos.ofFloored(player.getX(), y, player.getZ()));
        for (double distance = 0.5; distance <= extend.i(); distance += 0.5) {
            cells.add(BlockPos.ofFloored(player.getX() + heading.x * distance, y, player.getZ() + heading.z * distance));
        }
        for (BlockPos cell : cells) {
            if (!isFree(client, cell)) continue;
            Placement direct = against(client, cell);
            if (direct != null) return direct;
            // diagonal or floating cell: place a stepping block beside it first
            for (Direction side : SUPPORT_ORDER) {
                BlockPos step = cell.offset(side);
                if (side == Direction.UP || !isFree(client, step)) continue;
                Placement bridge = against(client, step);
                if (bridge != null) return bridge;
            }
        }
        return null;
    }

    private static boolean isFree(MinecraftClient client, BlockPos pos) {
        if (!client.world.getBlockState(pos).isReplaceable()) return false;
        Box box = new Box(pos);
        for (var other : client.world.getOtherEntities(null, box)) {
            if (other.canHit()) return false;
        }
        return true;
    }

    private Placement against(MinecraftClient client, BlockPos target) {
        ClientPlayerEntity player = client.player;
        Vec3d eye = player.getEyePos();
        for (Direction side : SUPPORT_ORDER) {
            BlockPos support = target.offset(side);
            BlockState state = client.world.getBlockState(support);
            if (state.isReplaceable() || state.getCollisionShape(client.world, support).isEmpty()) continue;
            if (opensSomething(state)) continue;
            Direction face = side.getOpposite();
            Vec3d hit = Vec3d.ofCenter(support).add(
                    face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            if (eye.distanceTo(hit) <= player.getBlockInteractionRange()) {
                return new Placement(target, support, face, hit);
            }
        }
        return null;
    }

    /** Right-clicking these would use them instead of placing against them. */
    private static boolean opensSomething(BlockState state) {
        Block block = state.getBlock();
        return state.hasBlockEntity() || block instanceof CraftingTableBlock || block instanceof BedBlock
                || block instanceof DoorBlock || block instanceof TrapdoorBlock || block instanceof FenceGateBlock
                || block instanceof ButtonBlock || block instanceof LeverBlock;
    }

    /** Returns true when placement may go ahead this tick. */
    private boolean aim(MinecraftClient client, Placement placement) {
        if (rotation.is("Off")) return true;
        ClientPlayerEntity player = client.player;
        Rotations.Rotation goal = Game.rotationTo(player, placement.hit());
        if (rotation.is("Visual")) {
            // model only: camera and movement direction stay untouched
            player.setHeadYaw(goal.yaw());
            player.setBodyYaw(goal.yaw());
            return true;
        }
        if (rotation.is("Pitch")) goal = new Rotations.Rotation(player.getYaw(), goal.pitch());
        Game.rotate(player, goal, "Smooth", turnSpeed.f());
        return Rotations.angleBetween(player.getYaw(), player.getPitch(), goal) < 8.0F;
    }

    private int findBlockSlot(MinecraftClient client) {
        int current = client.player.getInventory().getSelectedSlot();
        if (isUsable(client, client.player.getInventory().getStack(current))) return current;
        if (!autoSwitch.on()) return -1;
        for (int slot = 0; slot < 9; slot++) {
            if (isUsable(client, client.player.getInventory().getStack(slot))) return slot;
        }
        return -1;
    }

    private static boolean isUsable(MinecraftClient client, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) return false;
        Block block = item.getBlock();
        BlockState state = block.getDefaultState();
        return !(block instanceof FallingBlock) && !state.hasBlockEntity()
                && state.isFullCube(client.world, client.player.getBlockPos());
    }

    @Override
    public void onWorldRender(MinecraftClient client, float tickProgress) {
        if (!preview.on() || planned == null) return;
        Boxes.draw(new Box(planned.target()), color, 0.2F, 2.0F);
        Vec3d chest = client.player.getLerpedPos(tickProgress).add(0.0, 1.0, 0.0);
        GizmoDrawing.line(chest, planned.hit(), color.argb(1.0F), 2.0F).ignoreOcclusion();
    }
}
