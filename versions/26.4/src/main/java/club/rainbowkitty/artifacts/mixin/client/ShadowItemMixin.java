package club.rainbowkitty.artifacts.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import club.rainbowkitty.artifacts.client.ShadowRendering;

@Mixin(ItemModelResolver.class)
abstract class ShadowItemMixin {
    @Inject(method = "updateForTopItem", at = @At("TAIL"))
    private void artifacts$hideItemModel(ItemStackRenderState output, ItemStack stack,
            ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
        if (context == ItemDisplayContext.GUI || !ShadowRendering.hides(stack)) {
            return;
        }
        var layers = (ItemStackRenderStateAccessor) output;
        for (int index = 0, count = layers.artifacts$activeLayerCount(); index < count; index++) {
            var layer = layers.artifacts$layers()[index];
            var quads = ((ShadowItemLayerAccessor) (Object) layer).artifacts$quads();
            if (!quads.isEmpty()) {
                layer.setQuads(ShadowRendering.hideItemQuads(quads));
            }
        }
    }
}
