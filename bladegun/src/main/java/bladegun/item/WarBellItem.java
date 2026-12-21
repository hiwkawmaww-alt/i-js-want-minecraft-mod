package bladegun.item;

import bladegun.ModEntities;
import bladegun.entity.ShogunEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/** Ring it to summon the Giant Shogun about 12 blocks in front of you. Consumed on use. */
public class WarBellItem extends Item {
    public WarBellItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient) {
            ServerWorld sw = (ServerWorld) world;
            Vec3d look = player.getRotationVec(1.0f);
            int x = (int) Math.floor(player.getX() + look.x * 12);
            int z = (int) Math.floor(player.getZ() + look.z * 12);
            int y = sw.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);

            ShogunEntity boss = ModEntities.SHOGUN.create(sw);
            if (boss != null) {
                boss.refreshPositionAndAngles(x + 0.5, y, z + 0.5, player.getYaw() + 180.0f, 0.0f);
                sw.spawnEntity(boss);
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(x + 0.5, y, z + 0.5);
                    bolt.setCosmetic(true);
                    sw.spawnEntity(bolt);
                }
                sw.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 3.0f, 0.5f);
                player.sendMessage(Text.literal("\u00a74\u00a7l\u0e42\u0e0a\u0e01\u0e38\u0e19\u0e22\u0e31\u0e01\u0e29\u0e4c\u0e15\u0e37\u0e48\u0e19\u0e41\u0e25\u0e49\u0e27..."), true);
                if (!player.getAbilities().creativeMode) stack.decrement(1);
            }
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
