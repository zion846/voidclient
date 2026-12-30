package dev.voidclient.game;

import dev.voidclient.setting.BoolSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;

public record EntityFilter(BoolSetting players, BoolSetting hostiles, BoolSetting passives, BoolSetting invisibles) {
    public enum Kind {
        PLAYER, HOSTILE, PASSIVE
    }

    /** Returns the matched kind, or null when the entity is filtered out. */
    public Kind match(Entity entity, Entity self) {
        if (entity == self || !(entity instanceof LivingEntity) || entity instanceof ArmorStandEntity) return null;
        if (!entity.isAlive() || entity.isRemoved()) return null;
        if (entity.isInvisible() && !invisibles.on()) return null;
        if (entity instanceof PlayerEntity player) {
            return players.on() && !player.isSpectator() ? Kind.PLAYER : null;
        }
        if (entity instanceof Monster) return hostiles.on() ? Kind.HOSTILE : null;
        return passives.on() ? Kind.PASSIVE : null;
    }
}
