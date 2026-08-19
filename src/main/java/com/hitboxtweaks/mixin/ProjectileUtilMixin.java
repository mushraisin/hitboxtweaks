package com.hitboxtweaks.mixin;

import com.hitboxtweaks.HitboxConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Розширює лише ту коробку, по якій клієнт шукає ціль під прицілом.
 *
 * Розміри самої сутності при цьому не змінюються — тому нік, тінь, вогонь
 * і модель лишаються рівно там, де були у ванілі.
 */
@Mixin(ProjectileUtil.class)
public class ProjectileUtilMixin {

    @Redirect(
            method = "raycast(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Box;Ljava/util/function/Predicate;D)Lnet/minecraft/util/hit/EntityHitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getBoundingBox()Lnet/minecraft/util/math/Box;")
    )
    private static Box hitboxtweaks$expandTargetBox(Entity target) {
        Box box = target.getBoundingBox();

        HitboxConfig cfg = HitboxConfig.get();
        if (!cfg.isActive() || !(target instanceof PlayerEntity player)) {
            return box;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || player == client.player) {
            return box;
        }
        if (cfg.ignoreTeammates && client.player.isTeammate(player)) {
            return box;
        }
        if (cfg.isIgnored(player.getGameProfile() == null ? null : player.getGameProfile().getName())) {
            return box;
        }

        // ширина росте в обидва боки, висота — вгору, щоб коробка лишалась "на ногах"
        double dx = HitboxConfig.BASE_WIDTH * (cfg.widthScale - 1.0f) / 2.0;
        double dy = HitboxConfig.BASE_HEIGHT * (cfg.heightScale - 1.0f);
        return box.expand(dx, 0.0, dx).stretch(0.0, dy, 0.0);
    }
}
