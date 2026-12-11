package archives.tater.marksman;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class MarksmanClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Marksman.COIN_PROJECTILE, ThrownItemRenderer::new);
    }
}
