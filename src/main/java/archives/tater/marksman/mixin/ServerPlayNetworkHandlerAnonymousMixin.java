package archives.tater.marksman.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.entity.item.ItemEntity;

@Mixin(targets = "net.minecraft.server.network.ServerGamePacketListenerImpl$1")
public class ServerPlayNetworkHandlerAnonymousMixin {
    @Definition(id = "ItemEntity", type = ItemEntity.class)
    @Expression("? instanceof ItemEntity")
    @ModifyExpressionValue(
            method = "onAttack",
            at = @At("MIXINEXTRAS:EXPRESSION")
    )
    private boolean allowRicoshottableItems(boolean original) {
        return false;
    }
}
