package com.hitboxtweaks.mixin;

import com.hitboxtweaks.HitboxConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Масштабує хітбокс інших гравців на клієнті.
 *
 * Свого гравця не чіпаємо навмисно: його розміри використовуються для колізій
 * із блоками, і зміна призвела б до застрягання у стінах.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "getBaseDimensions", at = @At("RETURN"), cancellable = true)
    private void hitboxtweaks$scaleDimensions(EntityPose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        HitboxConfig cfg = HitboxConfig.get();
        if (!cfg.isActive()) {
            return;
        }

        Object self = this;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || self == client.player) {
            return;
        }

        if (cfg.ignoreTeammates && client.player.isTeammate((PlayerEntity) self)) {
            return;
        }

        EntityDimensions base = cir.getReturnValue();
        if (base != null) {
            cir.setReturnValue(base.scaled(cfg.widthScale, cfg.heightScale));
        }
    }
}
