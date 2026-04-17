package org.tyrann.madpig.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.tyrann.madpig.Madpig;
import org.tyrann.madpig.entity.MadPigEntity;

@OnlyIn(Dist.CLIENT)
public class MadPigRenderer extends MobRenderer<MadPigEntity, net.minecraft.client.model.PigModel<MadPigEntity>> {
    
    private static final ResourceLocation TEXTURE = 
        ResourceLocation.fromNamespaceAndPath(Madpig.MOD_ID, "textures/entity/mad_pig.png");

    public MadPigRenderer(EntityRendererProvider.Context context) {
        super(context, new net.minecraft.client.model.PigModel<>(context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PIG)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(MadPigEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(MadPigEntity entity, float entityYaw, float partialTicks, 
                      PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        
        poseStack.scale(1.0F, 1.0F, 1.0F);
        
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        
        poseStack.popPose();
    }
}
