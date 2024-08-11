package com.michaelsebero.portium.mods107.api;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipeList;

import java.util.Random;

/** Forge 1.7.10's {@code VillagerRegistry.IVillageTradeHandler}, which 1.12 dropped (it has careers and trades by registry events). */
public interface IVillageTradeHandler {

    void manipulateTradesForVillager(EntityVillager villager, MerchantRecipeList recipes, Random random);
}
