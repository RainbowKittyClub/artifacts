package club.rainbowkitty.artifacts.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;

import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.ItemRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import club.rainbowkitty.artifacts.Main;
import club.rainbowkitty.kalic0re.common.enchant.HiddenEquipmentStyle;
import club.rainbowkitty.kalic0re.common.enchant.HideEquipmentModelEnchantments;

/** 26.4 shades glint and texture in the same draw; keep the glint and the texture's alpha cutout. */
public final class ShadowRendering {
    private static final Identifier GLINT_SHADER = Identifier.fromNamespaceAndPath(Main.MOD_ID,
            "core/shadow_glint");
    private static final ColorTargetState GLINT_ONLY = new ColorTargetState(
            Optional.of(BlendFunction.GLINT), ColorTargetState.WRITE_COLOR);
    private static final ColorTargetState DEPTH_ONLY = new ColorTargetState(
            Optional.empty(), ColorTargetState.WRITE_NONE);

    private static final Map<Identifier, RenderType> ARMOR_TYPES = new ConcurrentHashMap<>();
    private static final Map<Identifier, ItemTypes> ITEM_TYPES = new ConcurrentHashMap<>();

    private ShadowRendering() {}

    public static boolean hides(ItemStack stack) {
        return HideEquipmentModelEnchantments.styleFor(stack) == HiddenEquipmentStyle.HIDDEN_GLINT;
    }

    public static RenderType armorGlint(Identifier texture) {
        return ARMOR_TYPES.computeIfAbsent(texture, key -> RenderType.create("artifacts_shadow_armor",
                setup(Pipelines.ARMOR, key)
                        .withTexture("GlintSampler", ItemFeatureRenderer.ENCHANTED_GLINT_ARMOR)
                        .setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING)
                        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                        .withForcedSolidModelPhase()
                        .createRenderSetup()));
    }

    public static ItemQuads hideItemQuads(ItemQuads quads) {
        var hidden = new ArrayList<BakedQuad>(quads.all().size());
        for (BakedQuad quad : quads.all()) {
            var material = quad.materialInfo();
            ItemTypes types = ITEM_TYPES.computeIfAbsent(material.sprite().atlasLocation(),
                    ShadowRendering::itemTypes);
            var replacement = new BakedQuad.MaterialInfo(material.sprite(), material.layer(),
                    types.depth(), types.glint(), types.special(), material.tintIndex(),
                    material.shadeDirectionOverride(), material.lightEmission());
            hidden.add(new BakedQuad(quad.position0(), quad.position1(), quad.position2(),
                    quad.position3(), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(),
                    quad.packedUV3(), quad.direction(), replacement));
        }
        // Neither pass belongs in OIT: cutout depth is needed even for an originally translucent quad.
        return new ItemQuads(hidden, hidden, List.of());
    }

    private static ItemTypes itemTypes(Identifier atlas) {
        return new ItemTypes(RenderType.create("artifacts_shadow_depth",
                setup(Pipelines.ITEM_DEPTH, atlas).createRenderSetup()),
                itemGlint("artifacts_shadow_item", atlas, Pipelines.ITEM_GLINT),
                itemGlint("artifacts_shadow_special", atlas, Pipelines.ITEM_SPECIAL));
    }

    private static RenderType itemGlint(String name, Identifier atlas, RenderPipeline pipeline) {
        return RenderType.create(name, setup(pipeline, atlas)
                .withTexture("GlintSampler", ItemFeatureRenderer.ENCHANTED_GLINT_ITEM)
                .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                .createRenderSetup());
    }

    private static RenderSetup.RenderSetupBuilder setup(RenderPipeline pipeline, Identifier texture) {
        return RenderSetup.nonOitBuilder(pipeline).withTexture("Sampler0", texture)
                .useLightmap().useOverlay();
    }

    private static RenderPipeline.Builder copy(RenderPipeline source, String name,
            ColorTargetState color) {
        var snippet = new RenderPipeline.Snippet(source.getShaders(), Optional.of(source.getShaderDefines()),
                Optional.of(source.getBindGroupLayouts()), new ColorTargetState[0], 0,
                Optional.ofNullable(source.getDepthStencilState()), Optional.of(source.getPolygonMode()),
                Optional.of(source.isCull()), source.getVertexFormatBindings().toArray(VertexFormat[]::new),
                Optional.of(source.getPrimitiveTopology()), source.pushConstantSize());
        return RenderPipeline.builder(snippet)
                .withLocation(Identifier.fromNamespaceAndPath(Main.MOD_ID, "pipeline/" + name))
                .withColorTargetState(color);
    }

    private static RenderPipeline itemPipeline(ItemRenderPipelineVariant variant, String name,
            boolean glint) {
        var vanilla = RenderPipelines.item(new RenderPipelines.ItemParameters(variant, null));
        var builder = copy(vanilla, name, glint ? GLINT_ONLY : DEPTH_ONLY);
        return (glint ? builder.withFragmentShader(GLINT_SHADER) : builder).build();
    }

    private static final class Pipelines {
        private static final RenderPipeline ARMOR = copy(RenderPipelines.entity(
                        new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.ARMOR_CUTOUT_NO_CULL_GLINT,
                                null)), "shadow_armor", GLINT_ONLY)
                .withFragmentShader(GLINT_SHADER)
                .withShaderDefine("ARTIFACTS_ARMOR")
                // Test against the wearer, but never replace their depth with the invisible armor.
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .withCull(true)
                .build();
        private static final RenderPipeline ITEM_DEPTH =
                itemPipeline(ItemRenderPipelineVariant.CUTOUT, "shadow_depth", false);
        private static final RenderPipeline ITEM_GLINT =
                itemPipeline(ItemRenderPipelineVariant.CUTOUT_GLINT, "shadow_item", true);
        private static final RenderPipeline ITEM_SPECIAL =
                itemPipeline(ItemRenderPipelineVariant.CUTOUT_GLINT_SPECIAL, "shadow_special", true);
    }

    private record ItemTypes(RenderType depth, RenderType glint, RenderType special) {}
}
