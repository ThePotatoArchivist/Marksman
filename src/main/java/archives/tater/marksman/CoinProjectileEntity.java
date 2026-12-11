package archives.tater.marksman;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class CoinProjectileEntity extends ThrowableItemProjectile {
    public CoinProjectileEntity(EntityType<? extends ThrowableItemProjectile> entityType, Level world) {
        super(entityType, world);
    }

    public CoinProjectileEntity(ItemStack stack, double x, double y, double z, Level world) {
        super(Marksman.COIN_PROJECTILE, x, y, z, world);
        setItem(stack);
    }

    public CoinProjectileEntity(ItemStack stack, LivingEntity owner, Level world) {
        super(Marksman.COIN_PROJECTILE, owner, world);
        setItem(stack);
    }

    public CoinProjectileEntity(Level world, @Nullable LivingEntity owner, ItemStack stack, Vec3 pos) {
        this(stack, pos.x, pos.y, pos.z, world);
        setOwner(owner);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.GOLD_NUGGET;
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        super.onHitEntity(entityHitResult);
        Entity entity = entityHitResult.getEntity();
        entity.hurt(this.damageSources().thrown(this, this.getOwner()), 1f); // TODO custom damage source
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide) {
            this.discard();
            level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), getItem(), 0, hitResult instanceof EntityHitResult ? 0.5 : 0, 0));
        }
    }
}
