package com.reelcraft.mixin;

import com.reelcraft.Recorder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    // Na koncu klatki: w glownym framebufferze jest juz caly obraz razem z GUI.
    @Inject(method = "render", at = @At("TAIL"))
    private void reelcraft$afterRender(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        Recorder.onFrameRendered(MinecraftClient.getInstance());
    }
}
