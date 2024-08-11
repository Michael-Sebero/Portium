package com.michaelsebero.portium.client;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.init.PortiumPotions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * The darkness effect's fog (1.19's FogRenderer.DarknessFogFunction): as the effect fades in over 22 ticks, the fog
 * closes in from the render distance to 15 blocks and its colour (and so the sky's) goes to black. 1.19 also pulses the
 * light map darker; that part is not done.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class DarknessFog {

    private static final int PADDING = 22;
    private static float factor;
    private static float factorO;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer player = Minecraft.getMinecraft().player;
        factorO = factor;
        float target = 0.0F;
        if (player != null && PortiumPotions.isRegistered(PortiumPotions.DARKNESS)) {
            PotionEffect effect = player.getActivePotionEffect(PortiumPotions.DARKNESS);
            if (effect != null && effect.getDuration() > PADDING) target = 1.0F;
        }
        float step = 1.0F / PADDING;
        factor = target > factor ? Math.min(target, factor + step) : Math.max(target, factor - step);
    }

    private static float factor(double partialTicks) {
        return (float) (factorO + (factor - factorO) * partialTicks);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderFog(EntityViewRenderEvent.RenderFogEvent event) {
        float f = factor(event.getRenderPartialTicks());
        if (f <= 0.0F) return;
        float distance = event.getFarPlaneDistance() + (15.0F - event.getFarPlaneDistance()) * f;
        GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
        GlStateManager.setFogStart(event.getFogMode() == -1 ? 0.0F : distance * 0.75F);
        GlStateManager.setFogEnd(distance);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColors(EntityViewRenderEvent.FogColors event) {
        float f = factor(event.getRenderPartialTicks());
        if (f <= 0.0F) return;
        float keep = 1.0F - f;
        event.setRed(event.getRed() * keep);
        event.setGreen(event.getGreen() * keep);
        event.setBlue(event.getBlue() * keep);
    }

    private DarknessFog() {}
}
