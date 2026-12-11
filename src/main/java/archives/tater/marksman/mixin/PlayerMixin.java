package archives.tater.marksman.mixin;

import archives.tater.marksman.Marksman;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {
    @Shadow public abstract void playSound(SoundEvent sound, float volume, float pitch);

    @Shadow public abstract SoundSource getSoundSource();

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, Level world) {
        super(entityType, world);
    }

    @Definition(id = "nextFloat", method = "Lnet/minecraft/util/RandomSource;nextFloat()F")
    @Expression("? = 0.02 * @(?.nextFloat())")
    @ModifyExpressionValue(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("MIXINEXTRAS:EXPRESSION")
    )
    private float removeRandomness1(float original, ItemStack stack) {
        return Marksman.isSingleCoin(stack) ? 0 : original;
    }

    @Definition(id = "nextFloat", method = "Lnet/minecraft/util/RandomSource;nextFloat()F")
    @Expression("?.nextFloat() - ?.nextFloat()")
    @ModifyExpressionValue(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("MIXINEXTRAS:EXPRESSION")
    )
    private float removeRandomness2(float original, ItemStack stack) {
        return Marksman.isSingleCoin(stack) ? 0 : original;
    }

    @WrapOperation(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE:LAST", target = "Lnet/minecraft/world/entity/item/ItemEntity;setDeltaMovement(DDD)V")
    )
    private void addOwnVelocity(ItemEntity instance, double vx, double vy, double vz, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
        if (!Marksman.isSingleCoin(stack)) {
            original.call(instance, vx, vy, vz);
            return;
        }
        var movement = getKnownMovement();
        original.call(instance,
                movement.x + Marksman.COIN_VEL_MULT * vx,
                (onGround() ? Marksman.OWN_VERT_VEL_MULT * movement.y : 0) + Marksman.COIN_VEL_MULT * vy + Marksman.COIN_VERT_VEL_ADD,
                movement.z + Marksman.COIN_VEL_MULT * vz);
    }

    @Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD")
    )
    private void playSound(ItemStack stack, boolean throwRandomly, boolean retainOwnership, CallbackInfoReturnable<ItemEntity> cir) {
        if (!level().isClientSide && !throwRandomly && Marksman.isSingleCoin(stack))
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_HIT_PLAYER, getSoundSource(), 0.2f, 1.2f + 0.2f * random.nextFloat());
    }
}
