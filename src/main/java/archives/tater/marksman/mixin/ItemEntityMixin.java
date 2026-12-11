package archives.tater.marksman.mixin;

import archives.tater.marksman.CoinProjectileEntity;
import archives.tater.marksman.Marksman;
import archives.tater.marksman.Ricoshottable;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@SuppressWarnings("UnstableApiUsage")
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin extends Entity implements Ricoshottable {
	@Shadow public abstract ItemStack getItem();

	@Shadow public abstract int getAge();

	public ItemEntityMixin(EntityType<?> type, Level world) {
		super(type, world);
	}

	@Override
	public ProjectileDeflection deflection(Projectile projectile) {
		return marksman$canBeRicoshotted() ? Marksman.AIM_AT_TARGET : super.deflection(projectile);
	}

	@Inject(
			method = "hurt",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;markHurt()V"),
			cancellable = true
	)
	private void handleCoinPunch(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (!source.isDirect() || !marksman$canBeRicoshotted(false)) return;
		var attacker = source.getEntity();
		if (attacker == null) return;
        var coinProjectile = new CoinProjectileEntity(level(), attacker instanceof LivingEntity livingEntity ? livingEntity : null, getItem(), position());
		coinProjectile.shootFromRotation(attacker, attacker.getXRot(), attacker.getYRot(), 0f, 1.5f, 0.1f);
		level().addFreshEntity(coinProjectile);
		discard();
		cir.setReturnValue(true);
	}

	@ModifyReturnValue(
			method = "isAttackable",
			at = @At("RETURN")
	)
	private boolean makeAttackable(boolean original) {
		return original || marksman$canBeRicoshotted(false);
	}

	@ModifyReturnValue(
			method = "isMergable",
			at = @At("RETURN")
	)
	private boolean preventMerge(boolean original) {
		return original && !marksman$canBeRicoshotted(false);
	}

	@Override
	public boolean marksman$canBeRicoshotted(boolean requireAge) {
		return !hasAttached(Marksman.RICOSHOTTED) && (!requireAge || getAge() > 6) && !onGround() && Marksman.isSingleCoin(getItem());
	}

	@Override
	public void marksman$setRicoshotted() {
		setAttached(Marksman.RICOSHOTTED, Unit.INSTANCE);
	}
}
