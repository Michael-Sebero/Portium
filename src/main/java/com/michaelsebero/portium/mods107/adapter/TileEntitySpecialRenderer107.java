package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.Mods107;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** What a 1.7.10 mod's tile renderers extend: 1.12's render calls 1.7.10's {@code renderTileEntityAt}, while the 1.7.10 mods' drawing is on. */
@SideOnly(Side.CLIENT)
public abstract class TileEntitySpecialRenderer107 extends TileEntitySpecialRenderer<TileEntity> {

    /** {@code renderTileEntityAt(tile, x, y, z, partialTicks)}. */
    public abstract void func_147500_a(TileEntity tile, double x, double y, double z, float partialTicks);

    @Override
    public void render(TileEntity tile, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (Mods107.rendering()) {
            com.michaelsebero.portium.mods107.client.DrawGuard107.run(this, getClass().getName(), () -> func_147500_a(tile, x, y, z, partialTicks));
        }
    }
}
