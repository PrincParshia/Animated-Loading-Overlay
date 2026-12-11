package princ.animatedloadingoverlay.client.renderer.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Objects;

public class AnimatedLoadingOverlayTextureProvider2d extends TextureProvider2d {

    public AnimatedLoadingOverlayTextureProvider2d() {
    }

    @Override
    public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
        Path path = Path.of("assets/", identifier.getNamespace(), identifier.getPath());

        NativeImage image;
        try (InputStream is = Objects.requireNonNull(this.getClass().getClassLoader().getResourceAsStream(path.toString()))) {
            image = NativeImage.read(is);
        }

        TextureMetadataSection metadata = new TextureMetadataSection(true, true, MipmapStrategy.MEAN, 0.0F);
        return new TextureContents(image, metadata);
    }
}
