package ru.antoxa;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
    modid = AntoxaMod.ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT
)
public class AntoxaRenderer
    extends MobRenderer<AntoxaEntity, AntoxaModel> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation(
            AntoxaMod.ID,
            "textures/entity/antoxa.png"
        );

    public AntoxaRenderer(
        EntityRendererProvider.Context context
    ) {
        super(context, new AntoxaModel(), 0.42F);

        this.addLayer(
            new AntoxaArmorLayer(this)
        );

        this.addLayer(
            new AntoxaFoodLayer(this)
        );
    }

    @Override
    protected void scale(AntoxaEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
        pose.scale(1F, 1.2F - 0.32F * entity.bend(partial), 1F);
    }

    @Override
    public ResourceLocation getTextureLocation(
        AntoxaEntity entity
    ) {
        return TEXTURE;
    }

    @SubscribeEvent
    public static void register(
        EntityRenderersEvent.RegisterRenderers event
    ) {
        event.registerEntityRenderer(
            AntoxaMod.ANTOXA.get(),
            AntoxaRenderer::new
        );
    }
}
