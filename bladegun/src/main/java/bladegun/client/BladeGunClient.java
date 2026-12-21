package bladegun.client;

import bladegun.ModEntities;
import bladegun.net.CutscenePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public class BladeGunClient implements ClientModInitializer {
    private static boolean active = false;
    private static boolean prevHud = false;
    private static int pendingId = -1;
    private static int age = 0;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.ROBOT, RobotRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHOGUN, ShogunRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(CutscenePayload.ID, (payload, context) -> {
            MinecraftClient mc = context.client();
            if (payload.start()) {
                if (!active) prevHud = mc.options.hudHidden;
                active = true;
                pendingId = payload.entityId();
                age = 0;
                mc.options.hudHidden = true;     // cinematic: hide HUD and hand
            } else {
                stop(mc);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!active) return;
            if (mc.world == null || mc.player == null) { stop(mc); return; }
            age++;
            Entity cam = mc.world.getEntityById(pendingId);
            if (cam != null) {
                if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
            } else if (age > 40) {
                stop(mc);                          // camera never arrived / was removed
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> stop(mc));
    }

    private static void stop(MinecraftClient mc) {
        if (!active) return;
        active = false;
        pendingId = -1;
        mc.options.hudHidden = prevHud;
        if (mc.player != null) mc.setCameraEntity(mc.player);
    }
}
