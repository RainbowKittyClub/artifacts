package club.rainbowkitty.artifacts.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import club.rainbowkitty.artifacts.client.ShadowRendering;

@Mixin(EquipmentLayerRenderer.class)
abstract class ShadowEquipmentMixin {
    private static final String RENDER_LAYERS = "renderLayers("
            + "Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;"
            + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;"
            + "Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "ILnet/minecraft/resources/Identifier;II)I";

    // Hide the trim, and let vanilla select the first armor layer for its usual glint.
    @WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object artifacts$hideTrim(ItemStack stack, DataComponentType<?> component,
            Operation<Object> original) {
        return ShadowRendering.hides(stack) ? null : original.call(stack, component);
    }

    @WrapOperation(method = RENDER_LAYERS, at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel("
            + "Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/rendertype/RenderType;III"
            + "Lnet/minecraft/client/renderer/texture/UvMapping;I)V"))
    private void artifacts$submitLayer(OrderedSubmitNodeCollector collector, Model<?> model,
            Object state, PoseStack pose, RenderType type, int light, int overlay, int tint,
            UvMapping uv, int outline, Operation<Void> original,
            @Local(argsOnly = true) ItemStack stack, @Local(ordinal = 1) Identifier layerTexture,
            @Local(index = 18) boolean renderShaderGlint) {
        if (!ShadowRendering.hides(stack)) {
            original.call(collector, model, state, pose, type, light, overlay, tint, uv, outline);
        } else if (renderShaderGlint) {
            original.call(collector, model, state, pose, ShadowRendering.armorGlint(layerTexture),
                    light, overlay, tint, uv, 0);
        }
    }
}
