package com.michaelsebero.portium.block.building;

import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 1.20's wood sets sound their own when used (BlockSetType: cherry_wood_door.open, bamboo_wood_button.click_on...):
 * the doors, trapdoors, fence gates, buttons and pressure plates given a set here play its sounds instead of 1.12's.
 */
public final class WoodSounds {

    /** A set's open/close (doors, trapdoors, gates) and on/off (buttons, pressure plates) sounds. */
    public static final class Set {
        public final SoundEvent doorOpen, doorClose, trapdoorOpen, trapdoorClose, gateOpen, gateClose, buttonOn, buttonOff, plateOn, plateOff;

        public Set(String set) {
            String b = "block." + set;
            this.doorOpen = PortiumSounds.create(b + "_door.open");
            this.doorClose = PortiumSounds.create(b + "_door.close");
            this.trapdoorOpen = PortiumSounds.create(b + "_trapdoor.open");
            this.trapdoorClose = PortiumSounds.create(b + "_trapdoor.close");
            this.gateOpen = PortiumSounds.create(b + "_fence_gate.open");
            this.gateClose = PortiumSounds.create(b + "_fence_gate.close");
            this.buttonOn = PortiumSounds.create(b + "_button.click_on");
            this.buttonOff = PortiumSounds.create(b + "_button.click_off");
            this.plateOn = PortiumSounds.create(b + "_pressure_plate.click_on");
            this.plateOff = PortiumSounds.create(b + "_pressure_plate.click_off");
        }
    }

    private static final Map<Block, Set> SETS = new IdentityHashMap<>();

    public static void give(Set set, Block... blocks) {
        for (Block block : blocks) SETS.put(block, set);
    }

    @Nullable
    public static Set of(Block block) {
        return SETS.get(block);
    }

    /**
     * For 1.12's playEvent of a door (1006 open, 1012 close), trapdoor (1007, 1013) or fence gate (1008, 1014): true if
     * the block's set played its own sound instead.
     */
    public static boolean playEvent(Block block, World world, @Nullable EntityPlayer player, int event, BlockPos pos) {
        Set set = SETS.get(block);
        if (set == null) return false;
        SoundEvent sound;
        switch (event) {
            case 1006: sound = set.doorOpen; break;
            case 1012: sound = set.doorClose; break;
            case 1007: sound = set.trapdoorOpen; break;
            case 1013: sound = set.trapdoorClose; break;
            case 1008: sound = set.gateOpen; break;
            case 1014: sound = set.gateClose; break;
            default: return false;
        }
        world.playSound(player, pos, sound, SoundCategory.BLOCKS, 1.0F, world.rand.nextFloat() * 0.1F + 0.9F);
        return true;
    }

    private WoodSounds() {}
}
