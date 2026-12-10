package io.github.krxwallo.cheatmode.mixins;

import io.github.krxwallo.cheatmode.hooks.ScreenHooks;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeInventoryScreen.class)
public class CreativeInventoryScreenMixin {
    @Inject(method = "removed()V", at = @At("TAIL"), require = 1)
    private void onRemoved(CallbackInfo ci) {
        ScreenHooks.INSTANCE.onCreativeScreenRemoved();
    }
}
