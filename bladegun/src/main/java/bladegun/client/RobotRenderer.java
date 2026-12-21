package bladegun.client;

import bladegun.BladeGun;
import bladegun.entity.RobotEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class RobotRenderer extends BipedEntityRenderer<RobotEntity, BipedEntityModel<RobotEntity>> {
    private static final Identifier TEXTURE = Identifier.of(BladeGun.MOD_ID, "textures/entity/robot.png");

    public RobotRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public Identifier getTexture(RobotEntity entity) {
        return TEXTURE;
    }
}
