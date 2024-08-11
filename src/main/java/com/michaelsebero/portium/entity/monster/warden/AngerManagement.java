package com.michaelsebero.portium.entity.monster.warden;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * 1.19's AngerManagement: the warden's anger at each suspect (at most 150, falling by one each update), suspects that
 * left the loaded world kept by their UUID until they come back. The top suspect is an angry one first, a player
 * before a mob, then the angriest.
 */
public class AngerManagement {

    public static final int MAX_ANGER = 150;
    private int conversionDelay = new java.util.Random().nextInt(3);
    int highestAnger;
    final List<Entity> suspects = new ArrayList<>();
    final Map<Entity, Integer> angerBySuspect = new HashMap<>();
    final Map<UUID, Integer> angerByUuid = new HashMap<>();

    /** Called every 20 ticks. */
    public void tick(World world, Predicate<Entity> filter) {
        if (--this.conversionDelay <= 0) {
            this.convertFromUuids(world);
            this.conversionDelay = 2;
        }
        for (Iterator<Map.Entry<UUID, Integer>> it = this.angerByUuid.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Integer> entry = it.next();
            if (entry.getValue() <= 1) it.remove();
            else entry.setValue(entry.getValue() - 1);
        }
        for (Iterator<Map.Entry<Entity, Integer>> it = this.angerBySuspect.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Entity, Integer> entry = it.next();
            int anger = entry.getValue();
            Entity entity = entry.getKey();
            if (anger > 1 && filter.test(entity) && !entity.isDead) {
                entry.setValue(anger - 1);
            } else {
                this.suspects.remove(entity);
                it.remove();
                // Unloaded or gone to another dimension (dead, but not killed): kept by UUID.
                boolean killed = entity instanceof EntityLivingBase && ((EntityLivingBase) entity).getHealth() <= 0.0F;
                if (anger > 1 && entity.isDead && !killed) this.angerByUuid.put(entity.getUniqueID(), anger - 1);
            }
        }
        this.sortAndUpdateHighestAnger();
    }

    private void sortAndUpdateHighestAnger() {
        this.highestAnger = 0;
        for (Entity suspect : this.suspects) this.highestAnger = Math.max(this.highestAnger, this.angerBySuspect.getOrDefault(suspect, 0));
        this.suspects.sort((a, b) -> {
            if (a.equals(b)) return 0;
            int i = this.angerBySuspect.getOrDefault(a, 0);
            int j = this.angerBySuspect.getOrDefault(b, 0);
            boolean angryA = AngerLevel.byAnger(i).isAngry();
            boolean angryB = AngerLevel.byAnger(j).isAngry();
            if (angryA != angryB) return angryA ? -1 : 1;
            boolean playerA = a instanceof EntityPlayer;
            boolean playerB = b instanceof EntityPlayer;
            if (playerA != playerB) return playerA ? -1 : 1;
            return Integer.compare(j, i);
        });
    }

    private void convertFromUuids(World world) {
        if (!(world instanceof WorldServer)) return;
        for (Iterator<Map.Entry<UUID, Integer>> it = this.angerByUuid.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Integer> entry = it.next();
            Entity entity = ((WorldServer) world).getEntityFromUuid(entry.getKey());
            if (entity != null) {
                this.angerBySuspect.put(entity, entry.getValue());
                this.suspects.add(entity);
                it.remove();
            }
        }
    }

    public int increaseAnger(Entity entity, int amount) {
        boolean added = !this.angerBySuspect.containsKey(entity);
        int anger = Math.min(MAX_ANGER, this.angerBySuspect.getOrDefault(entity, 0) + amount);
        this.angerBySuspect.put(entity, anger);
        if (added) {
            Integer kept = this.angerByUuid.remove(entity.getUniqueID());
            if (kept != null) anger += kept;
            this.angerBySuspect.put(entity, anger);
            this.suspects.add(entity);
        }
        this.sortAndUpdateHighestAnger();
        return anger;
    }

    public void clearAnger(Entity entity) {
        this.angerBySuspect.remove(entity);
        this.suspects.remove(entity);
        this.sortAndUpdateHighestAnger();
    }

    @Nullable
    private Entity topSuspect(Predicate<Entity> filter) {
        for (Entity suspect : this.suspects) if (filter.test(suspect)) return suspect;
        return null;
    }

    public int getActiveAnger(@Nullable Entity target) {
        return target == null ? this.highestAnger : this.angerBySuspect.getOrDefault(target, 0);
    }

    @Nullable
    public EntityLivingBase getActiveEntity(Predicate<Entity> filter) {
        Entity top = this.topSuspect(filter);
        return top instanceof EntityLivingBase ? (EntityLivingBase) top : null;
    }

    public NBTTagList save() {
        NBTTagList list = new NBTTagList();
        for (Entity suspect : this.suspects) list.appendTag(pair(suspect.getUniqueID(), this.angerBySuspect.getOrDefault(suspect, 0)));
        for (Map.Entry<UUID, Integer> entry : this.angerByUuid.entrySet()) list.appendTag(pair(entry.getKey(), entry.getValue()));
        return list;
    }

    private static NBTTagCompound pair(UUID uuid, int anger) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("uuid", uuid);
        tag.setInteger("anger", anger);
        return tag;
    }

    public void load(NBTTagList list) {
        this.angerByUuid.clear();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (tag.hasUniqueId("uuid")) this.angerByUuid.put(tag.getUniqueId("uuid"), tag.getInteger("anger"));
        }
    }
}
