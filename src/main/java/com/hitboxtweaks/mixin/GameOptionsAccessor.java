package com.hitboxtweaks.mixin;

import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Доступ до списку клавіш гри — потрібен, щоб прибрати нашу клавішу
 * з екрана «Управління» без перезапуску.
 */
@Mixin(GameOptions.class)
public interface GameOptionsAccessor {

    @Accessor("allKeys")
    KeyBinding[] getAllKeys();

    @Accessor("allKeys")
    @Mutable
    void setAllKeys(KeyBinding[] keys);
}
