package com.michaelsebero.portium.mods107.shim;

/** 1.7.10's sound names ("random.pop", "mob.zombie.say") as 1.12's resource names ("entity.item.pickup" ...); others pass on as they are. */
final class Sounds107 {

    static String modernName(String name) {
        switch (name) {
            case "random.pop": return "entity.item.pickup";
            case "random.click": return "ui.button.click";
            case "random.orb": return "entity.experience_orb.pickup";
            case "random.fizz": return "block.fire.extinguish";
            case "random.bow": return "entity.arrow.shoot";
            case "random.explode": return "entity.generic.explode";
            case "random.levelup": return "entity.player.levelup";
            case "random.break": return "entity.item.break";
            case "random.drink": return "entity.generic.drink";
            case "random.eat": return "entity.generic.eat";
            case "random.door_open": return "block.wooden_door.open";
            case "random.door_close": return "block.wooden_door.close";
            case "random.chestopen": return "block.chest.open";
            case "random.chestclosed": return "block.chest.close";
            case "note.harp": return "block.note.harp";
            case "fire.fire": return "block.fire.ambient";
            case "fire.ignite": return "item.flintandsteel.use";
            case "liquid.water": return "block.water.ambient";
            case "liquid.lava": return "block.lava.ambient";
            case "liquid.lavapop": return "block.lava.pop";
            case "mob.zombie.say": return "entity.zombie.ambient";
            case "mob.zombie.hurt": return "entity.zombie.hurt";
            case "mob.zombie.death": return "entity.zombie.death";
            case "mob.skeleton.say": return "entity.skeleton.ambient";
            case "mob.skeleton.hurt": return "entity.skeleton.hurt";
            case "mob.skeleton.death": return "entity.skeleton.death";
            case "mob.endermen.portal": return "entity.endermen.teleport";
            case "mob.ghast.fireball": return "entity.ghast.shoot";
            case "mob.wither.idle": return "entity.wither.ambient";
            case "mob.chicken.say": return "entity.chicken.ambient";
            case "mob.cow.say": return "entity.cow.ambient";
            case "mob.sheep.say": return "entity.sheep.ambient";
            case "mob.pig.say": return "entity.pig.ambient";
            case "mob.bat.takeoff": return "entity.bat.takeoff";
            case "step.stone": return "block.stone.step";
            case "step.grass": return "block.grass.step";
            case "dig.stone": return "block.stone.break";
            case "dig.wood": return "block.wood.break";
            case "dig.grass": return "block.grass.break";
            case "dig.gravel": return "block.gravel.break";
            case "dig.sand": return "block.sand.break";
            case "dig.glass": return "block.glass.break";
            default: return name.indexOf(':') >= 0 ? name : name.toLowerCase(java.util.Locale.ROOT);
        }
    }

    private Sounds107() {}
}
