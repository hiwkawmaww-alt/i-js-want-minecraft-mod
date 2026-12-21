package bladegun.client;

import bladegun.BladeGun;
import bladegun.entity.ShogunEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class ShogunRenderer extends BipedEntityRenderer<ShogunEntity, BipedEntityModel<ShogunEntity>> {
    private static final Identifier TEXTURE = Identifier.of(BladeGun.MOD_ID, "textures/entity/shogun.png");

    public ShogunRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 1.5f);
    }

    @Override
    protected void scale(ShogunEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(2.5f, 2.5f, 2.5f);
    }

    @Override
    public Identifier getTexture(ShogunEntity entity) {
        return TEXTURE;
    }
}
