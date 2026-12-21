package bladegun;

import bladegun.entity.RobotEntity;
import bladegun.entity.ShogunEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

public class ModEntities {
    public static final EntityType<RobotEntity> ROBOT = register("robot",
            EntityType.Builder.create(RobotEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).maxTrackingRange(8));

    public static final EntityType<ShogunEntity> SHOGUN = register("shogun",
            EntityType.Builder.create(ShogunEntity::new, SpawnGroup.MONSTER).dimensions(1.6f, 4.9f).maxTrackingRange(16).makeFireImmune());

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        Identifier id = Identifier.of(BladeGun.MOD_ID, name);
        return Registry.register(Registries.ENTITY_TYPE, id, builder.build(id.toString()));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(ROBOT, RobotEntity.createRobotAttributes());
        FabricDefaultAttributeRegistry.register(SHOGUN, ShogunEntity.createShogunAttributes());

        SpawnRestriction.register(ROBOT, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ROBOT, 25, 1, 3);
    }
}
