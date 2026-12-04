package net.sashakyotoz.variousworld.common.blocks.entities.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class IBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, TableBlockRenderState> {
    public void renderItem(ItemStackRenderState item, PoseStack poseStack, SubmitNodeCollector nodeCollector, int light) {
        item.submit(poseStack, nodeCollector, light, OverlayTexture.NO_OVERLAY, 0);
    }

    @Override
    public void extractRenderState(T blockEntity, TableBlockRenderState renderState, float partialTick, Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, renderState, partialTick, cameraPosition, breakProgress);
        Level level = blockEntity.getLevel();
        if (level != null) {
            BlockPos above = blockEntity.getBlockPos().above();
            int blockLight = Math.max(level.getBrightness(LightLayer.BLOCK, above), level.getLightEmission(blockEntity.getBlockPos()));
            int skyLight = level.getBrightness(LightLayer.SKY, above);
            renderState.topLight = blockLight << 4 | skyLight << 20;
        } else {
            renderState.topLight = 0xF000F0;
        }
    }

    @Override
    public TableBlockRenderState createRenderState() {
        return new TableBlockRenderState();
    }
}
