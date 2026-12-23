package club.rainbowkitty.artifacts.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;

@Mixin(ItemStackRenderState.LayerRenderState.class)
interface ShadowItemLayerAccessor {
    @Accessor("quads")
    ItemQuads artifacts$quads();
}
