package dev.aurora.mixin;

import dev.aurora.Config;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.Properties.class)
public class WorldTimeMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void aurora$time(CallbackInfoReturnable<Long> cir) {
        long time = Config.forcedTime();
        if (time >= 0) cir.setReturnValue(time);
    }
}
