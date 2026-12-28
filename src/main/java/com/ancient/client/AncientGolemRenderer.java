package com.ancient.client;
import com.ancient.AncientGolemEntity;
import com.ancient.AncientMod;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.IronGolemEntityModel;
import net.minecraft.util.Identifier;

public class AncientGolemRenderer extends MobEntityRenderer<AncientGolemEntity, IronGolemEntityModel<AncientGolemEntity>> {
    public AncientGolemRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new IronGolemEntityModel<>(ctx.getPart(EntityModelLayers.IRON_GOLEM)), 0.7f);
    }
    @Override
    public Identifier getTexture(AncientGolemEntity e) { return AncientMod.id("textures/entity/ancient_golem.png"); }
}
