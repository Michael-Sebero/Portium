package com.michaelsebero.portium.handler;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.init.Content120;
import com.michaelsebero.portium.network.LastDeathMessage;
import com.michaelsebero.portium.network.PortiumNetwork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.KilledByPlayer;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.conditions.RandomChance;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;

import javax.annotation.Nullable;

/** 1.19 and 1.20's item rules outside the items: the player's last death (recovery compass) and the elder guardian's trim. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class Items120 {

    private static final String LAST_DEATH = Tags.MOD_ID + ":LastDeath";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        NBTTagCompound death = new NBTTagCompound();
        death.setInteger("dim", player.dimension);
        death.setLong("pos", new BlockPos(player).toLong());
        player.getEntityData().setTag(LAST_DEATH, death);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        NBTTagCompound old = event.getOriginal().getEntityData();
        if (old.hasKey(LAST_DEATH)) event.getEntityPlayer().getEntityData().setTag(LAST_DEATH, old.getCompoundTag(LAST_DEATH).copy());
    }

    @SubscribeEvent
    public static void onLogin(PlayerLoggedInEvent event) {
        sync(event.player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerRespawnEvent event) {
        sync(event.player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerChangedDimensionEvent event) {
        sync(event.player);
    }

    /** The player's last death position, or null; {@link #lastDeathDimension} gives its dimension. */
    @Nullable
    public static BlockPos lastDeath(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        return data.hasKey(LAST_DEATH) ? BlockPos.fromLong(data.getCompoundTag(LAST_DEATH).getLong("pos")) : null;
    }

    public static int lastDeathDimension(EntityPlayer player) {
        return player.getEntityData().getCompoundTag(LAST_DEATH).getInteger("dim");
    }

    private static void sync(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            PortiumNetwork.CHANNEL.sendTo(new LastDeathMessage(lastDeath(player), lastDeathDimension(player)), (EntityPlayerMP) player);
        }
    }

    /** 1.20: an elder guardian killed by a player drops the tide armour trim one time in five. */
    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        net.minecraft.item.Item tide = Content120.TEMPLATES.get("tide");
        if (tide == null || !event.getName().equals(new ResourceLocation("entities/elder_guardian"))) return;
        if (event.getTable().getPool(Tags.MOD_ID + ":tide") != null) return;
        event.getTable().addPool(new LootPool(
                new net.minecraft.world.storage.loot.LootEntry[]{new LootEntryItem(tide, 1, 0, new LootFunction[0], new LootCondition[0], "minecraft:tide_armor_trim_smithing_template")},
                new LootCondition[]{new KilledByPlayer(false), new RandomChance(0.2F)}, new RandomValueRange(1), new RandomValueRange(0),
                Tags.MOD_ID + ":tide"));
    }

    private Items120() {}

    /** Allays hear a note block within 16 blocks (1.12 has no vibrations; NOTE_BLOCK_PLAY's radius). */
    @SubscribeEvent
    public static void onNoteBlock(net.minecraftforge.event.world.NoteBlockEvent.Play event) {
        net.minecraft.world.World world = event.getWorld();
        if (world.isRemote) return;
        net.minecraft.util.math.BlockPos pos = event.getPos();
        for (com.michaelsebero.portium.entity.passive.EntityAllay allay : world.getEntitiesWithinAABB(com.michaelsebero.portium.entity.passive.EntityAllay.class,
                new net.minecraft.util.math.AxisAlignedBB(pos).grow(16.0D))) {
            if (allay.getDistanceSq(pos) <= 256.0D && !allay.isAIDisabled()) allay.hearNoteblock(pos);
        }
    }
}
