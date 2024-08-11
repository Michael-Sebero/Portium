package com.michaelsebero.portium.compat;

import com.michaelsebero.portium.client.BiomeBlend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.embeddedt.embeddium.impl.gui.framework.TextComponent;
import org.taumc.celeritas.api.OptionGroupConstructionEvent;
import org.taumc.celeritas.api.options.control.SliderControl;
import org.taumc.celeritas.api.options.structure.Option;
import org.taumc.celeritas.api.options.structure.OptionFlag;
import org.taumc.celeritas.api.options.structure.OptionImpact;
import org.taumc.celeritas.api.options.structure.OptionImpl;
import org.taumc.celeritas.api.options.structure.OptionStorage;
import org.taumc.celeritas.api.options.structure.StandardOptions;

import java.util.List;

/**
 * Embeddium Legacy's video settings screen replaces vanilla's, which hides Portium's Biome Blend slider, and its own
 * Biome Blend option does nothing while Portium sets the radius (Embeddium Legacy meshes with Portium's radius). So its
 * option is swapped for Portium's: 1.13's Off to 15x15, saved in options.txt as before. Loaded only when Embeddium
 * Legacy is installed.
 */
@SideOnly(Side.CLIENT)
final class EmbeddiumOptions {

    private static final OptionStorage<Object> STORAGE = new OptionStorage<Object>() {
        @Override
        public Object getData() {
            return this;
        }

        @Override
        public void save() {
            Minecraft.getMinecraft().gameSettings.saveOptions();
        }
    };

    static void register() {
        OptionGroupConstructionEvent.BUS.addListener(EmbeddiumOptions::onGroup);
    }

    private static void onGroup(OptionGroupConstructionEvent event) {
        List<Option<?>> options = event.getOptions();
        for (int i = 0; i < options.size(); i++) {
            Option<?> option = options.get(i);
            if (option.getId() != null && option.getId().matches(StandardOptions.Option.BIOME_BLEND)) {
                options.set(i, biomeBlend());
            }
        }
    }

    private static OptionImpl<Object, Integer> biomeBlend() {
        return OptionImpl.createBuilder(int.class, STORAGE)
                .setId(StandardOptions.Option.BIOME_BLEND.cast())
                .setName(TextComponent.literal(I18n.hasKey(BiomeBlend.TRANSLATION) ? I18n.format(BiomeBlend.TRANSLATION) : "Biome Blend"))
                .setTooltip(TextComponent.translatable("sodium.options.biome_blend.tooltip"))
                .setControl(option -> new SliderControl(option, 0, 7, 1,
                        v -> TextComponent.literal(v == 0 ? I18n.format("options.off") : (v * 2 + 1) + "x" + (v * 2 + 1))))
                .setBinding((storage, value) -> BiomeBlend.setRadius(value), storage -> BiomeBlend.getRadius())
                .setImpact(OptionImpact.LOW)
                .setFlags(OptionFlag.REQUIRES_RENDERER_RELOAD)
                .build();
    }

    private EmbeddiumOptions() {}
}
