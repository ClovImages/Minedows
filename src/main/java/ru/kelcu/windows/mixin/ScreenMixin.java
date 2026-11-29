package ru.kelcu.windows.mixin;

import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.kelcu.windows.Windows;
import ru.kelcu.windows.screens.DesktopScreen;
import ru.kelcuprum.alinlib.AlinLib;
import ru.kelcuprum.alinlib.gui.GuiUtils;

import static ru.kelcuprum.alinlib.gui.Colors.BLACK_ALPHA;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow
    protected Font font;

    @Shadow
    public abstract void init(int i, int j);

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Shadow
    protected abstract void init();

    @Shadow
    private boolean initialized;

    @Shadow
    @Final
    public static Identifier MENU_BACKGROUND;

    @Inject(method = "extractRenderState", at=@At("RETURN"))
    public void render(GuiGraphicsExtractor guiGraphics, int i, int j, float f, CallbackInfo ci){
//        String debug = String.format("mX: %s | mY: %s", i, j);
//        guiGraphics.drawString(font, debug, 5, 5, 0xFF000000, false);
    }

    @Inject(method = "extractBlurredBackground", at=@At("HEAD"), cancellable = true)
    public void renderBackground(GuiGraphicsExtractor guiGraphics, CallbackInfo ci){
        Screen s = (Screen) (Object) this;
        if(s instanceof DesktopScreen || Minecraft.getInstance().gui.screen() instanceof DesktopScreen || DesktopScreen.currentRenderedWindow != null) ci.cancel();
        if(s instanceof TitleScreen || s instanceof PauseScreen || s instanceof OptionsScreen || s instanceof OptionsSubScreen){
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("minecraft", "textures/block/dirt.png"), 0, 0, 0, 0, width, height, 32, 32, 0xFF5B5B5B);
        }
    }
    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at=@At("HEAD"), cancellable = true)
    public void renderMenuBackgroundTexture(GuiGraphicsExtractor guiGraphics, CallbackInfo ci){
        Screen s = (Screen) (Object) this;
        if(s instanceof DesktopScreen) return;
        else if(Minecraft.getInstance().gui.screen() instanceof DesktopScreen || DesktopScreen.currentRenderedWindow != null) ci.cancel();
        if(s instanceof TitleScreen || s instanceof PauseScreen || s instanceof OptionsScreen || s instanceof OptionsSubScreen){
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("minecraft", "textures/block/dirt.png"), 0, 0, 0, 0, width, height, 32, 32, 0xFF5B5B5B);
        }
    }
    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V", at=@At("HEAD"), cancellable = true)
    public void renderMenuBackgroundTexture(GuiGraphicsExtractor guiGraphics, int i, int j, int k, int l, CallbackInfo ci){
        Screen s = (Screen) (Object) this;
        if(s instanceof DesktopScreen) return;
        else if(Minecraft.getInstance().gui.screen() instanceof DesktopScreen || DesktopScreen.currentRenderedWindow != null) ci.cancel();
        if(s instanceof TitleScreen || s instanceof PauseScreen || s instanceof OptionsScreen || s instanceof OptionsSubScreen){
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("minecraft", "textures/block/dirt.png"), 0, 0, 0, 0, width, height, 32, 32, 0xFF5B5B5B);
        }
    }
    @Inject(method = "extractPanorama", at=@At("HEAD"), cancellable = true)
    public void renderPanorama(GuiGraphicsExtractor guiGraphics, float f, CallbackInfo ci){
        Screen s = (Screen) (Object) this;
        if(!(s instanceof DesktopScreen) && Minecraft.getInstance().gui.screen() instanceof DesktopScreen) ci.cancel();
        if((Minecraft.getInstance().gui.screen() instanceof DesktopScreen && Windows.config.getNumber("WALLPAPER.TYPE", 3).intValue() != 2) || DesktopScreen.currentRenderedWindow != null) ci.cancel();
        if(s instanceof TitleScreen || s instanceof PauseScreen || s instanceof OptionsScreen || s instanceof OptionsSubScreen){
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, GuiUtils.getResourceLocation("minecraft", "textures/block/dirt.png"), 0, 0, 0, 0, width, height, 32, 32, 0xFF5B5B5B);
        }
    }
}
