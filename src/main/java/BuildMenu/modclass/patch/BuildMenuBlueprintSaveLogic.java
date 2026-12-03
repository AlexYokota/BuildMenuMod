package BuildMenu.modclass.patch;

import java.util.List;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintStore;
import necesse.engine.save.SaveData;
import necesse.entity.mobs.PlayerMob;

public class BuildMenuBlueprintSaveLogic {

    public static void apply(PlayerMob player, SaveData save) {
        List<BuildMenuBlueprint> blueprints = BuildMenuBlueprintStore.getBlueprints(player);
        if (blueprints.isEmpty()) {
            return;
        }
        SaveData container = new SaveData("BUILDMENU_BLUEPRINTS");
        for (BuildMenuBlueprint blueprint : blueprints) {
            SaveData entry = new SaveData("BLUEPRINT");
            entry.addInt("id", blueprint.id);
            entry.addSafeString("name", blueprint.name);
            entry.addSafeString("script", blueprint.script);
            entry.addSafeString("previewImage", blueprint.previewImage);
            container.addSaveData(entry);
        }
        save.addSaveData(container);
    }
}