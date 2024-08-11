package com.michaelsebero.portium.item;

import com.michaelsebero.portium.network.LastDeathMessage;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * 1.19's recovery compass: points to where its holder last died, in that dimension; anywhere else (or before any death)
 * it spins. The death is the client's copy of the player's last death ({@link LastDeathMessage}), as 1.19's is.
 */
public class ItemRecoveryCompass extends Item {

    public ItemRecoveryCompass() {
        setCreativeTab(CreativeTabs.TOOLS);
        addPropertyOverride(new ResourceLocation("angle"), new net.minecraft.item.IItemPropertyGetter() {
            @SideOnly(Side.CLIENT)
            double rotation;
            @SideOnly(Side.CLIENT)
            double rota;
            @SideOnly(Side.CLIENT)
            long lastUpdateTick;

            @Override
            @SideOnly(Side.CLIENT)
            public float apply(ItemStack stack, @Nullable World world, @Nullable EntityLivingBase holder) {
                if (holder == null && !stack.isOnItemFrame()) return 0.0F;
                boolean held = holder != null;
                Entity entity = held ? holder : stack.getItemFrame();
                if (world == null) world = entity.world;
                BlockPos death = LastDeathMessage.clientDeath(world.provider.getDimension());
                double angle;
                if (death != null) {
                    double yaw = held ? entity.rotationYaw : MathHelper.wrapDegrees(180 + ((EntityItemFrame) entity).facingDirection.getHorizontalIndex() * 90);
                    yaw = MathHelper.positiveModulo(yaw / 360.0D, 1.0D);
                    double to = Math.atan2(death.getZ() + 0.5D - entity.posZ, death.getX() + 0.5D - entity.posX) / (Math.PI * 2D);
                    angle = 0.5D - (yaw - 0.25D - to);
                } else {
                    angle = Math.random();
                }
                if (held && world.getTotalWorldTime() != this.lastUpdateTick) {
                    this.lastUpdateTick = world.getTotalWorldTime();
                    double delta = MathHelper.positiveModulo(angle - this.rotation + 0.5D, 1.0D) - 0.5D;
                    this.rota += delta * 0.1D;
                    this.rota *= 0.8D;
                    this.rotation = MathHelper.positiveModulo(this.rotation + this.rota, 1.0D);
                }
                return MathHelper.positiveModulo((float) (held ? this.rotation : angle), 1.0F);
            }
        });
    }
}
