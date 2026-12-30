package dev.voidclient.module.combat;

import dev.voidclient.game.ActionLock;
import dev.voidclient.game.BlockMiner;
import dev.voidclient.game.EntityFilter;
import dev.voidclient.game.Game;
import dev.voidclient.math.Geometry;
import dev.voidclient.math.Rotations;
import dev.voidclient.module.Category;
import dev.voidclient.module.Module;
import dev.voidclient.setting.BoolSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.ModeSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

public final class AuraModule extends Module {
    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting hostiles = add(new BoolSetting("Hostiles", false));
    private final BoolSetting passives = add(new BoolSetting("Passives", false));
    private final BoolSetting invisibles = add(new BoolSetting("Invisibles", false));
    private final BoolSetting skipTeam = add(new BoolSetting("Skip Teammates", true));
    private final BoolSetting lineOfSight = add(new BoolSetting("Require Line of Sight", true));
    private final NumberSetting acquireRange = add(new NumberSetting("Acquire Range", 4.5, 2, 8, 0.1));
    private final NumberSetting attackRange = add(new NumberSetting("Attack Range", 3.0, 2, 6, 0.1));
    private final NumberSetting fov = add(new NumberSetting("FOV", 360, 30, 360, 5));
    private final ModeSetting priority = add(new ModeSetting("Priority", "Distance", "Distance", "Health", "Angle"));
    private final ModeSetting rotation = add(new ModeSetting("Rotation", "Smooth", "Off", "Smooth", "Snap"));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed", 35, 5, 90, 1));
    private final ModeSetting aimPoint = add(new ModeSetting("Aim Point", "Body", "Head", "Body", "Feet"));
    private final BoolSetting autoAttack = add(new BoolSetting("Auto Attack", true));
    private final NumberSetting charge = add(new NumberSetting("Min Cooldown", 0.95, 0, 1, 0.05));
    private final BoolSetting weaponOnly = add(new BoolSetting("Weapon Only", false));
    private final BoolSetting highlight = add(new BoolSetting("Highlight Target", true));
    private final ColorSetting color = add(new ColorSetting("Highlight Color", 0xFF4D6D));

    private final EntityFilter filter = new EntityFilter(players, hostiles, passives, invisibles);
    private LivingEntity target;

    public AuraModule() {
        super("aura", "Aura", Category.COMBAT);
        turnSpeed.showWhen(() -> rotation.is("Smooth"));
    }

    /** Current target, or null. */
    public LivingEntity target() {
        return isEnabled() ? target : null;
    }

    @Override
    protected void onDisable(MinecraftClient client) {
        target = null;
    }

    @Override
    public void onWorldChange() {
        target = null;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (!Game.canAct(client)) {
            target = null;
            return;
        }
        ClientPlayerEntity player = client.player;
        if (target == null || !isValid(client, target)) target = select(client);
        if (target == null || !ActionLock.isFree() || BlockMiner.isActive() || player.isUsingItem()) return;
        if (weaponOnly.on() && !isWeapon(player.getMainHandStack())) return;
        ActionLock.claim();

        // attack on the angle the server already has, then turn for the next tick
        if (autoAttack.on() && canHit(player, target) && player.getAttackCooldownProgress(0.5F) >= charge.f()) {
            client.interactionManager.attackEntity(player, target);
            player.swingHand(Hand.MAIN_HAND);
        }
        if (!rotation.is("Off")) {
            Game.rotate(player, Game.rotationTo(player, aimAt(target)), rotation.get(), turnSpeed.f());
        }
    }

    private LivingEntity select(MinecraftClient client) {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !isValid(client, living)) continue;
            double score = switch (priority.get()) {
                case "Health" -> living.getHealth() + living.getAbsorptionAmount();
                case "Angle" -> angleTo(client.player, living);
                default -> client.player.squaredDistanceTo(living);
            };
            if (score < bestScore) {
                best = living;
                bestScore = score;
            }
        }
        return best;
    }

    private boolean isValid(MinecraftClient client, LivingEntity entity) {
        ClientPlayerEntity player = client.player;
        if (filter.match(entity, player) == null || entity.getEntityWorld() != client.world) return false;
        if (!entity.isAttackable() || (skipTeam.on() && player.isTeammate(entity))) return false;
        if (distance(player, entity) > acquireRange.get()) return false;
        if (fov.get() < 360 && angleTo(player, entity) > fov.f() / 2.0F) return false;
        return !lineOfSight.on() || player.canSee(entity);
    }

    private Vec3d aimAt(LivingEntity entity) {
        Box box = entity.getBoundingBox();
        double height = box.maxY - box.minY;
        double fraction = switch (aimPoint.get()) {
            case "Head" -> 0.85;
            case "Feet" -> 0.15;
            default -> 0.5;
        };
        return new Vec3d((box.minX + box.maxX) / 2.0, box.minY + height * fraction, (box.minZ + box.maxZ) / 2.0);
    }

    private float angleTo(ClientPlayerEntity player, LivingEntity entity) {
        return Rotations.angleBetween(player.getYaw(), player.getPitch(), Game.rotationTo(player, aimAt(entity)));
    }

    private static double distance(ClientPlayerEntity player, Entity entity) {
        Vec3d eye = player.getEyePos();
        Box box = entity.getBoundingBox();
        return Geometry.distanceToBox(eye.x, eye.y, eye.z, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    /** The current look ray touches the target within both the set range and vanilla reach. */
    private boolean canHit(ClientPlayerEntity player, LivingEntity entity) {
        double reach = Math.min(attackRange.get(), player.getEntityInteractionRange());
        Vec3d eye = player.getEyePos();
        Box box = entity.getBoundingBox();
        return Geometry.rayHitsBox(new double[]{eye.x, eye.y, eye.z},
                Rotations.direction(player.getYaw(), player.getPitch()), reach,
                new double[]{box.minX, box.minY, box.minZ}, new double[]{box.maxX, box.maxY, box.maxZ});
    }

    private static boolean isWeapon(ItemStack stack) {
        return stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES) || stack.getItem() == Items.MACE;
    }

    @Override
    public void onWorldRender(MinecraftClient client, float tickProgress) {
        if (!highlight.on() || target == null || target.isRemoved()) return;
        Vec3d lerped = target.getLerpedPos(tickProgress);
        Box box = target.getBoundingBox().offset(
                lerped.x - target.getX(), lerped.y - target.getY(), lerped.z - target.getZ()).expand(0.05);
        GizmoDrawing.box(box, DrawStyle.stroked(color.argb(1.0F), 2.5F)).ignoreOcclusion();
    }
}
