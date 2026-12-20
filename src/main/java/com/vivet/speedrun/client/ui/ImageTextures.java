package com.vivet.speedrun.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public final class ImageTextures {
    private ImageTextures() {
    }

    public static TextureResources register(Identifier id, String label, NativeImage image) {
        TextureResources texture = TextureResources.from2dImage(() -> label, image);
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
        return texture;
    }

    public static void rewrite(TextureResources texture, NativeImage image) {
        image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
    }
}
