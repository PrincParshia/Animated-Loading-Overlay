package princ.animatedloadingoverlay.client.mixin.gui.screens;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import princ.animatedloadingoverlay.client.duck.pack.resources.SimpleReloadInstanceDuck;
import princ.animatedloadingoverlay.client.renderer.texture.AnimatedLoadingOverlayTextureProvider2d;
import princ.animatedloadingoverlay.client.sounds.LoadingOverlaySoundInstance;

import java.util.Optional;
import java.util.function.Consumer;

import static princ.animatedloadingoverlay.client.Constants.*;

@Mixin(value = LoadingOverlay.class, priority = 5000)
public class LoadingOverlayMixin {

    @Shadow
    @Final
    private static int LOGO_BACKGROUND_COLOR;

    @Shadow
    @Final
    private ReloadInstance reload;

    @Shadow
    @Final
    private boolean fadeIn;

    @Shadow
    private long fadeOutStart;

    @Shadow
    private long fadeInStart;

    @Shadow
    private static int replaceAlpha(int color, int alpha) {
        throw new UnsupportedOperationException("Implemented via mixin");
    }

    @Unique
    long animatedLoadingOverlay$start = -1L;

    @Unique
    private long animatedLoadingOverlay$progressBarFadeInStart = -1L;

    @Unique
    LoadingOverlaySoundInstance animatedLoadingOverlay$sound;

    @Inject(method = "<init>", at = @At("TAIL"))
    void animatedLoadingOverlay$init(Minecraft minecraft, ReloadInstance reload, Consumer<Optional<Throwable>> onFinish, boolean fadeIn, CallbackInfo callbackInfo) {
        LoadingOverlaySoundInstance sound = new LoadingOverlaySoundInstance();
        sound.load(minecraft, SOUND);
        this.animatedLoadingOverlay$sound = sound;
    }

    @Inject(method = "registerTextures", at = @At("HEAD"))
    private static void animatedLoadingOverlay$registerTextures(TextureManager textureManager, CallbackInfo callbackInfo) {
        for (Identifier sheet : SHEET) {
            textureManager.registerProvider(sheet, new AnimatedLoadingOverlayTextureProvider2d());
            textureManager.getTexture(sheet);
        }
    }

    @WrapOperation(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"
            )
    )
    void animatedLoadingOverlay$fill(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int col, Operation<Void> original) {
        this.animatedLoadingOverlay$fill(graphics);
    }

    @WrapOperation(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
                    ordinal = 0
            )
    )
    void animatedLoadingOverlay$blit(GuiGraphicsExtractor graphics, GuiPipeline guiPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int srcWidth, int srcHeight, int textureWidth, int textureHeight, int color, Operation<Void> original) {
        this.animatedLoadingOverlay$blit(graphics, color);
    }

    @WrapOperation(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
                    ordinal = 1
            )
    )
    void animatedLoadingOverlay$skipBlit(GuiGraphicsExtractor instance, GuiPipeline guiPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int srcWidth, int srcHeight, int textureWidth, int textureHeight, int color, Operation<Void> original) {
    }

    @WrapOperation(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;extractProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"
            )
    )
    void animatedLoadingOverlay$extractProgressBar(LoadingOverlay instance, GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, float fade, Operation<Void> original) {
        long now = Util.getMillis();

        boolean fadeIn = this.reload instanceof SimpleReloadInstanceDuck reloadDuck && reloadDuck.animatedLoadingOverlay$finished();
        float alpha;

        if (fadeIn) {
            if (this.animatedLoadingOverlay$progressBarFadeInStart == -1L) {
                this.animatedLoadingOverlay$progressBarFadeInStart = now;
            }
            float fadeInAnim = this.animatedLoadingOverlay$progressBarFadeInStart > -1L ? (float) (now - this.animatedLoadingOverlay$progressBarFadeInStart) / 500.0F : -1.0F;
            alpha = Mth.clampedLerp(fadeInAnim, 0.0F, 1.0F);
        } else {
            alpha = 0.0F;
        }

        original.call(instance, graphics, x0, y0, x1, y1, fade * alpha);
    }

    @Unique
    void animatedLoadingOverlay$fill(GuiGraphicsExtractor graphics) {
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        long now = Util.getMillis();

        int height = (int) (Math.min(screenWidth / ASPECT_RATIO, screenHeight) * SCALE);
        int width = (int) (height * ASPECT_RATIO);
        int x = (screenWidth - width) / 2;
        int y = (screenHeight - height) / 2;

        float fadeOutAnim = this.fadeOutStart > -1L ? (float) (now - this.fadeOutStart) / 1000.0F : -1.0F;
        float fadeInAnim = this.fadeInStart > -1L ? (float) (now - this.fadeInStart) / 500.0F : -1.0F;
        int alpha;

        if (fadeOutAnim >= 1.0F) {
            alpha = Mth.ceil((1.0F - Mth.clampedLerp(fadeOutAnim - 1.0F, 0.0F, 1.0F)) * 255);
        } else if (this.fadeIn) {
            alpha = Mth.ceil(Mth.clampedLerp(fadeInAnim, 0.0F, 1.0F) * 255);
        } else {
            alpha = 255;
        }

        int color = replaceAlpha(LOGO_BACKGROUND_COLOR, alpha);

        graphics.fill(0, 0, screenWidth, y, color);
        graphics.fill(0, y + height, screenWidth, screenHeight, color);
        graphics.fill(0, y, x, y + height, color);
        graphics.fill(x + width, y, screenWidth, y + height, color);
    }

    @Unique
    void animatedLoadingOverlay$blit(GuiGraphicsExtractor graphics, int color) {
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        long now = Util.getMillis();

        if (this.animatedLoadingOverlay$start == -1L) {
            this.animatedLoadingOverlay$start = now;
            this.animatedLoadingOverlay$sound.play();
            if (this.reload instanceof SimpleReloadInstanceDuck reloadDuck) {
                reloadDuck.animatedLoadingOverlay$finished(false);
            }
        }

        long frame = ((now - this.animatedLoadingOverlay$start) * FPS) / 1000L;
        int frameIndex = (int) Math.min(frame, FRAMES - 1);

        int sheetIndex = frameIndex / FRAMES_PER_SHEET;
        int frameInSheet = frameIndex % FRAMES_PER_SHEET;

        Identifier texture = SHEET[sheetIndex];
        boolean lastSheet = sheetIndex == SHEETS - 1;

        int col = frameInSheet % COLS;
        int row = frameInSheet / COLS;

        float u = lastSheet ? 0.0F : col * FRAME_WIDTH;
        float v = lastSheet ? 0.0F : row * FRAME_HEIGHT;

        int textureWidth = lastSheet ? FRAME_WIDTH : SHEET_WIDTH;
        int textureHeight = lastSheet ? FRAME_HEIGHT : SHEET_HEIGHT;

        int height = (int) (Math.min(screenWidth / ASPECT_RATIO, screenHeight) * SCALE);
        int width = (int) (height * ASPECT_RATIO);
        int x = (screenWidth - width) / 2;
        int y = (screenHeight - height) / 2;

        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, FRAME_WIDTH, FRAME_HEIGHT, textureWidth, textureHeight, color);

        if (frameIndex >= FRAMES - 1) {
            if (this.reload instanceof SimpleReloadInstanceDuck reloadDuck) {
                reloadDuck.animatedLoadingOverlay$finished(true);
            }
        }
    }
}
