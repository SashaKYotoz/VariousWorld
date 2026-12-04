package net.sashakyotoz.variousworld.client.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;
import net.sashakyotoz.variousworld.VariousWorld;
import net.sashakyotoz.variousworld.client.models.WanderingZombieModel;
import net.sashakyotoz.variousworld.common.entities.WanderingZombieEntity;

public class WanderingZombieRenderer extends HumanoidMobRenderer<WanderingZombieEntity, ZombieRenderState, WanderingZombieModel<ZombieRenderState>> {
    private static final Identifier ZOMBIE_LOCATION = VariousWorld.createVWLocation("textures/entity/wandering_zombie.png");

    public WanderingZombieRenderer(EntityRendererProvider.Context context) {
        super(context, new WanderingZombieModel<>(context.bakeLayer(WanderingZombieModel.LAYER_LOCATION)), 0.5F);
        this.addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel::new), context.getEquipmentRenderer()));
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public void extractRenderState(WanderingZombieEntity entity, ZombieRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.isAggressive = entity.isAggressive();
    }

    @Override
    protected void scale(ZombieRenderState state, PoseStack poseStack) {
        float scaleModifier = state.isBaby ? 0.5F : 1.0F;
        poseStack.scale(scaleModifier, scaleModifier, scaleModifier);
        super.scale(state, poseStack);
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return ZOMBIE_LOCATION;
    }
}
