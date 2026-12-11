package archives.tater.marksman.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.server.network.ServerGamePacketListenerImpl$1")
public class ServerPlayNetworkHandlerAnonymousMixin {
    @Shadow @Final Entity val$target;
    @Shadow @Final ServerGamePacketListenerImpl field_28963;

    @Inject(
            method = "attack",
            at = @At("HEAD"),
            cancellable = true)
    private void allowRicoshottableItems(CallbackInfo ci) {
        // This is kind of hacky but it's really the only way to do it without getting mixinextras expressions
        if (!(val$target instanceof ItemEntity)) return;
        field_28963.player.attack(val$target);
        ci.cancel();
    }
}
