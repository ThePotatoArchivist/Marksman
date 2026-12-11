package archives.tater.marksman;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Predicate;

import static archives.tater.marksman.Util.getTargetPos;
import static archives.tater.marksman.Util.minBy;


@SuppressWarnings("UnstableApiUsage")
public class Marksman implements ModInitializer {
	public static final String MOD_ID = "marksman";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final AttachmentType<Unit> RICOSHOTTED = AttachmentRegistry.create(id("ricoshotted"), builder -> builder
			.initializer(() -> Unit.INSTANCE)
			.persistent(Unit.CODEC)
			.syncWith(StreamCodec.unit(Unit.INSTANCE), AttachmentSyncPredicate.all())
	);

	public static final EntityType<CoinProjectileEntity> COIN_PROJECTILE = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			id("coin"),
			EntityType.Builder.<CoinProjectileEntity>of(CoinProjectileEntity::new, MobCategory.MISC)
					.sized(0.25f, 0.25f)
					.clientTrackingRange(4)
					.updateInterval(10)
					.build()
	);

	public static final TagKey<Item> COIN_TAG = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "coin"));

	public static final float COIN_VEL_MULT = 2;
	public static final float COIN_VERT_VEL_ADD = 0.2f;
	public static final float OWN_VERT_VEL_MULT = 0.5f;

	public static final ProjectileDeflection AIM_AT_TARGET = (projectile, hitEntity, random) -> {
		if (hitEntity instanceof Ricoshottable ricoshottable)
			ricoshottable.marksman$setRicoshotted();
		
		var owner = projectile.getOwner() instanceof Player player
				? player
				: hitEntity instanceof ItemEntity itemEntity && itemEntity.getOwner() != null
						? itemEntity.getOwner()
						: projectile.getOwner();
		var target = owner != null && hitEntity != null ? getTarget(projectile.level(), owner, hitEntity, random) : null;

		if (hitEntity != null) {
			projectile.setPos(hitEntity.position());
			hitEntity.setDeltaMovement(projectile.getDeltaMovement().normalize().scale(0.2));
			hitEntity.hasImpulse = true;
		}
        var targetVelocity = target == null ? Vec3.ZERO : target.getKnownMovement();
		var targetDelta = target == null
				? new Vec3(2 * random.nextDouble() - 1, 2 * random.nextDouble() - 1, 2 * random.nextDouble() - 1)
				: getTargetPos(target, 1 / 3.0).subtract(projectile.position());
		var power = (float) projectile.getDeltaMovement().length() + 0.5f;
		var approxTime = Mth.ceil(targetDelta.length() / power);
		var fallen = target == null || target.onGround() ? 0 : 0.5 * -target.getGravity() * approxTime * approxTime;
		var aimDelta = targetDelta.add(targetVelocity.scale(approxTime)).add(0, fallen, 0);
		var horizontalDistance = aimDelta.multiply(1, 0, 1).length();

		if (projectile instanceof AbstractArrow persistentProjectile)
			persistentProjectile.setBaseDamage(persistentProjectile.getBaseDamage() + 1f);
		projectile.setOwner(owner);
		projectile.shoot(aimDelta.x, aimDelta.y + (projectile.isNoGravity() || projectile instanceof AbstractHurtingProjectile ? 0 : horizontalDistance * 0.2F * 1.6f / power), targetDelta.z, power, 0);
		projectile.setPos(projectile.position().subtract(projectile.getDeltaMovement()));
		projectile.playSound(SoundEvents.ARROW_HIT_PLAYER, 0.8f, 0.8f + 0.2f * random.nextFloat());
	};

	public static boolean isSingleCoin(ItemStack stack) {
		return stack.is(COIN_TAG) && stack.getCount() == 1;
	}

	public static @Nullable Entity getTarget(Level world, Entity owner, Entity hitEntity, RandomSource random) {
		var ricoshottables = world.getEntities(hitEntity, AABB.ofSize(hitEntity.position(), 16, 16, 16), Ricoshottable::canBeRicoshotted);
		if (!ricoshottables.isEmpty())
			return minBy(ricoshottables, entity -> entity.distanceToSqr(hitEntity));
		if (!(owner instanceof LivingEntity livingEntity)) return null;
		if (livingEntity instanceof Mob mobEntity && isValidTarget(owner, hitEntity, mobEntity.getTarget()))
			return mobEntity.getTarget();
		if (isValidTarget(owner, hitEntity, livingEntity.getLastHurtMob())) return livingEntity.getLastHurtMob();
		if (isValidTarget(owner, hitEntity, livingEntity.getLastAttacker())) return livingEntity.getLastAttacker();
		var targets = world.getEntities(hitEntity, AABB.ofSize(hitEntity.position(), 64, 16, 64), Util.and(getTargetPredicate(owner), entity1 -> isValidTarget(owner, hitEntity, entity1)));
		if (!targets.isEmpty())
			return minBy(targets, entity -> entity.distanceToSqr(hitEntity));
		return null;
	}

	private static boolean isValidTarget(Entity owner, Entity source, @Nullable Entity target) {
		if (target == null || target == owner || !target.isAlive()) return false;
		var targetPos = getTargetPos(target, 0.75);
        return targetPos.closerThan(source.position(), 64, 16)
				&& source.level().clip(new ClipContext(source.position(), targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source)).getType() != HitResult.Type.BLOCK;
    }

	private static @Nullable Predicate<Entity> getTargetPredicate(Entity entity) {
		return entity instanceof Mob mobEntity
				? entity1 -> entity1 instanceof LivingEntity livingEntity && mobEntity.canAttack(livingEntity)
				: entity instanceof Player
					? entity1 -> entity1 instanceof Enemy || entity1 instanceof Player || entity1 instanceof Mob mobEntity && mobEntity.getTarget() == entity || entity1 instanceof LivingEntity livingEntity && livingEntity.getLastHurtMob() == entity
					: null;
	}

	private static final List<String> COIN_ADDING_MODS = List.of(
			"camphor",
			"extravaganza",
			"terrifictickets",
			"impillagers",
			"zeldacraft",
			"createdeco"
	);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ResourceManagerHelper.registerBuiltinResourcePack(
				id("vanilla_coins"),
				FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow(),
				COIN_ADDING_MODS.stream().anyMatch(FabricLoader.getInstance()::isModLoaded)
						? ResourcePackActivationType.NORMAL
						: ResourcePackActivationType.DEFAULT_ENABLED
		);
	}
}
