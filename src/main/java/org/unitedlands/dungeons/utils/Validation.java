package org.unitedlands.dungeons.utils;

import org.bukkit.Material;

public class Validation {

    public static Material parseBlockMaterial(String value) {
        var material = Material.matchMaterial(value);
        if (material == null || !material.isBlock() || material.isAir())
            return null;
        return material;
    }

}
