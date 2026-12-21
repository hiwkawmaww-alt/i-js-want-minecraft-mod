package bladegun.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Fires a long beam and detonates a huge explosion where it lands. */
public class PlanetBreakerItem extends Item {
    public PlanetBreakerItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient) {
            ServerWorld sw = (ServerWorld) world;
            Vec3d start = player.getEyePos();
            Vec3d end = start.add(player.getRotationVec(1.0f).multiply(128));
            BlockHitResult hit = world.raycast(new RaycastContext(start, end,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            Vec3d impact = hit.getPos();

            double len = start.distanceTo(impact);
            Vec3d dir = impact.subtract(start).normalize();
            for (double d = 1.5; d < len; d += 0.8) {
                sw.spawnParticles(ParticleTypes.END_ROD,
                        start.x + dir.x * d, start.y + dir.y * d - 0.2, start.z + dir.z * d,
                        1, 0, 0, 0, 0);
            }
            world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM,
                    SoundCategory.PLAYERS, 2.0f, 0.8f);
            Vec3d look = player.getRotationVec(1.0f);
            player.addVelocity(-look.x * 1.2, 0.25, -look.z * 1.2);
            player.velocityModified = true;
            world.createExplosion(player, impact.x, impact.y, impact.z, 10.0f, World.ExplosionSourceType.TNT);
        }
        player.getItemCooldownManager().set(this, 60);
        return TypedActionResult.success(stack, world.isClient);
    }
}
