package bladegun.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Rapid-fire hitscan plasma rifle. The beam pierces every enemy in its line. */
public class PlasmaRepeaterItem extends Item {
    public PlasmaRepeaterItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient) {
            ServerWorld sw = (ServerWorld) world;
            Vec3d start = player.getEyePos();
            Vec3d end = start.add(player.getRotationVec(1.0f).multiply(60));
            BlockHitResult hit = sw.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, player));
            Vec3d impact = hit.getPos();

            Box area = new Box(start, impact).expand(1.0);
            for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, area, t -> t != player && t.isAlive())) {
                if (e.getBoundingBox().expand(0.3).raycast(start, impact).isPresent()) {
                    e.timeUntilRegen = 0;
                    e.damage(sw.getDamageSources().playerAttack(player), 7.0f);
                }
            }
            Vec3d dir = impact.subtract(start).normalize();
            double len = start.distanceTo(impact);
            for (double d = 1.0; d < len; d += 0.7) {
                sw.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, start.x + dir.x * d, start.y + dir.y * d - 0.2,
                        start.z + dir.z * d, 1, 0, 0, 0, 0);
            }
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 6, 0.2, 0.2, 0.2, 0.1);
            sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 0.8f, 1.9f);
            stack.damage(1, player, EquipmentSlot.MAINHAND);
        }
        player.getItemCooldownManager().set(this, 4);
        return TypedActionResult.success(stack, world.isClient);
    }
}
