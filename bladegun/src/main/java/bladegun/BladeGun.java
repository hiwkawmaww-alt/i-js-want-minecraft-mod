package bladegun;

import bladegun.entity.RobotEntity;
import bladegun.entity.ShogunEntity;
import bladegun.net.CutscenePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class BladeGun implements ModInitializer {
    public static final String MOD_ID = "bladegun";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(CutscenePayload.ID, CutscenePayload.CODEC);
        ModBlocks.init();
        ModEntities.init();
        ModItems.init();

        ServerTickEvents.END_SERVER_TICK.register(server -> Cutscene.tickAll());
        // clean up a leftover camera entity if the game crashed mid-cutscene
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity.getCommandTags().contains("bladegun_cam") && !Cutscene.owns(entity)) {
                entity.discard();
            }
        });

        // ---- story: talk to village NPCs (replaces the villager trade screen) ----
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (entity instanceof VillagerEntity) {
                boolean elder = entity.getCommandTags().contains("bladegun_elder");
                boolean smith = entity.getCommandTags().contains("bladegun_smith");
                if (elder || smith) {
                    if (hand == Hand.MAIN_HAND && !world.isClient && player instanceof ServerPlayerEntity sp) {
                        if (elder) Story.talkElder(sp); else Story.talkSmith(sp);
                    }
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });

        // ---- story: the sealed altar in the shrine releases Kusanagi ----
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.getBlockState(hit.getBlockPos()).isOf(ModBlocks.SEALED_ALTAR)) return ActionResult.PASS;
            if (hand == Hand.MAIN_HAND && !world.isClient && player instanceof ServerPlayerEntity sp) {
                Story.touchAltar(sp, (ServerWorld) world, hit.getBlockPos());
            }
            return ActionResult.SUCCESS;
        });

        // ---- story: quest kills ----
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity p) {
                if (entity instanceof RobotEntity) Story.onRobotKill(p);
                else if (entity instanceof ShogunEntity) Story.onBossKill(p);
            }
        });

        // keep quest progress after dying
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
                newPlayer.getCommandTags().addAll(oldPlayer.getCommandTags()));
    }
}
