package BuildMenu.modclass.patch;

import java.util.HashSet;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockStore;
import necesse.engine.save.SaveData;
import necesse.entity.mobs.PlayerMob;

public class BuildMenuRecipeUnlockSaveLogic {

    public static void apply(PlayerMob player, SaveData save) {
        HashSet<Integer> unlocks = BuildMenuRecipeUnlockStore.getUnlocks(player);
        if (unlocks.isEmpty()) {
            return;
        }
        SaveData container = new SaveData("BUILDMENU_RECIPE_UNLOCKS");
        for (int hash : unlocks) {
            SaveData entry = new SaveData("UNLOCK");
            entry.addInt("hash", hash);
            container.addSaveData(entry);
        }
        save.addSaveData(container);
    }
}