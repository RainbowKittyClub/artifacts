package club.rainbowkitty.artifacts;

import net.fabricmc.api.ClientModInitializer;

//? if <26.3
import net.minecraft.client.renderer.rendertype.RenderType;

//? if <26.3
import club.rainbowkitty.kalic0re.common.enchant.client.HiddenRendering;

/** Client entrypoint; builds the render types the hide-model mixins draw with. */
public class ClientMain implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Newer versions construct Shadow's render types when first needed.
        //? if <26.3
        HiddenRendering.init(Main.MOD_ID, RenderType::create);
    }
}
