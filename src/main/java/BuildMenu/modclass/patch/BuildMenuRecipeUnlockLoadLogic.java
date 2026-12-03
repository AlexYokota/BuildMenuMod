package BuildMenu.modclass.patch;

import java.util.HashSet;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockStore;
import necesse.engine.save.LoadData;
import necesse.entity.mobs.PlayerMob;

public class BuildMenuRecipeUnlockLoadLogic {

    public static void apply(PlayerMob player, LoadData save) {
        LoadData container = save.getFirstLoadDataByName("BUILDMENU_RECIPE_UNLOCKS");
        if (container == null) {
            return;
        }
        HashSet<Integer> loaded = new HashSet<>();
        for (LoadData entry : container.getLoadDataByName("UNLOCK")) {
            int hash = entry.getInt("hash", Integer.MIN_VALUE);
            if (hash == Integer.MIN_VALUE) {
                continue;
            }
            loaded.add(hash);
        }
        BuildMenuRecipeUnlockStore.loadForPlayer(player, loaded);
    }
}