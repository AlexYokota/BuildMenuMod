package BuildMenu.modclass.patch;

import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import necesse.engine.save.LoadData;
import necesse.entity.mobs.PlayerMob;

public class BuildMenuBlueprintLoadLogic {

    public static void apply(PlayerMob player, LoadData save) {
        LoadData container = save.getFirstLoadDataByName("BUILDMENU_BLUEPRINTS");
        if (container == null) {
            return;
        }
        List<BuildMenuBlueprint> loaded = new ArrayList<>();
        int highestID = -1;
        for (LoadData entry : container.getLoadDataByName("BLUEPRINT")) {
            int id = entry.getInt("id", -1);
            String name = entry.getSafeString("name", null);
            String script = entry.getSafeString("script", null);
            String previewImage = entry.getSafeString("previewImage", "");
            if (id < 0 || name == null || script == null) {
                continue;
            }
            loaded.add(new BuildMenuBlueprint(id, name, script, previewImage));
            highestID = Math.max(highestID, id);
        }
        BuildMenuBlueprintStore.loadForPlayer(player, loaded, highestID + 1);
    }
}