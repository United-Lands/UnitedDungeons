package org.unitedlands.dungeons.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.inventory.Inventory;
import org.unitedlands.UnitedLib;
import org.unitedlands.dungeons.classes.LootSet;
import org.unitedlands.utils.United;

public class LootGenerator {

    public static List<LootSet> parseLoot(String lootString) {
        var result = new ArrayList<LootSet>();
        if (lootString == null || lootString.isEmpty())
            return result;

        for (var lootSet : lootString.split(";")) {
            var lootAmountSplits = lootSet.split("#");
            if (lootAmountSplits.length != 2)
                continue;

            try {
                int minAmount, maxAmount;
                var amountSplit = lootAmountSplits[1].split("-");
                if (amountSplit.length == 2) {
                    minAmount = Integer.parseInt(amountSplit[0]);
                    maxAmount = Integer.parseInt(amountSplit[1]);
                } else {
                    minAmount = Integer.parseInt(amountSplit[0]);
                    maxAmount = minAmount;
                }

                var lootPercentSplits = lootAmountSplits[0].split("%");
                if (lootPercentSplits.length == 1) {
                    result.add(new LootSet(lootAmountSplits[0], minAmount, maxAmount, 1.0));
                } else if (lootPercentSplits.length == 2) {
                    result.add(new LootSet(lootPercentSplits[1], minAmount, maxAmount,
                            Double.parseDouble(lootPercentSplits[0]) / 100));
                }
            } catch (NumberFormatException ex) {
                United.logger().error("Could not parse loot entry '" + lootSet + "': " + ex.getMessage());
            }
        }

        return result;
    }

    public static LootSet getRandomLoot(List<LootSet> lootTable) {
        double totalChance = 0.0;
        for (LootSet lootSet : lootTable) {
            totalChance += lootSet.getChance();
        }

        // Normalize if totalChance > 1.0
        if (totalChance > 1.0) {
            for (LootSet lootSet : lootTable) {
                lootSet.setChance(lootSet.getChance() / totalChance);
            }
            totalChance = 1.0;
        }

        double random = Math.random(); // [0.0, 1.0)
        double cumulative = 0.0;

        for (LootSet lootSet : lootTable) {
            cumulative += lootSet.getChance();
            if (random < cumulative) {
                return lootSet;
            }
        }

        // Remaining chance goes to "no loot"
        return null;
    }

    public static void addLootToInventory(Inventory inv, LootSet lootSet, String context) {
        var itemStack = UnitedLib.getInstance().getItemFactory().getItemStack(lootSet.getItem(), lootSet.getMinAmount(),
                lootSet.getMaxAmount());
        if (itemStack == null) {
            United.logger().error("Could not generate ItemStack " + lootSet.getItem() + ":" + lootSet.getMinAmount() + "-"
                    + lootSet.getMaxAmount() + " for " + context);
            return;
        }

        var random = ThreadLocalRandom.current();

        int amount = itemStack.getAmount();
        if (amount <= 0)
            return;

        int maxStack = Math.max(1, itemStack.getMaxStackSize());
        int minSplits = (amount + maxStack - 1) / maxStack;
        int maxSplits = Math.max(minSplits, Math.min(amount, 3));
        int splits = random.nextInt(minSplits, maxSplits + 1);

        int[] splitAmounts = new int[splits];
        int remaining = amount;
        for (int i = 0; i < splits - 1; i++) {
            int stacksLeft = splits - i - 1;
            int lower = Math.max(1, remaining - maxStack * stacksLeft);
            int upper = Math.min(maxStack, remaining - stacksLeft);
            int split = random.nextInt(lower, upper + 1);
            splitAmounts[i] = split;
            remaining -= split;
        }
        splitAmounts[splits - 1] = remaining;

        List<Integer> emptySlots = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null)
                emptySlots.add(i);
        }

        int lostAmount = 0;
        for (int splitAmount : splitAmounts) {
            if (emptySlots.isEmpty()) {
                lostAmount += splitAmount;
                continue;
            }
            int slotIndex = emptySlots.remove(random.nextInt(emptySlots.size()));
            var subStack = itemStack.clone();
            subStack.setAmount(splitAmount);
            inv.setItem(slotIndex, subStack);
        }

        if (lostAmount > 0) {
            United.logger().error("Inventory full, could not add " + lostAmount + " of " + amount + " "
                    + lootSet.getItem() + " for " + context);
        }
    }

}
