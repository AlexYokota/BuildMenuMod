package BuildMenu.modclass.util;

import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;

public class BuildMenuBlueprintClientCache {

    private static List<BuildMenuBlueprint> blueprints = new ArrayList<>();

    public static void setBlueprints(List<BuildMenuBlueprint> newBlueprints) {
        blueprints = newBlueprints;
    }

    public static List<BuildMenuBlueprint> getBlueprints() {
        return blueprints;
    }

    public static BuildMenuBlueprint getBlueprint(int id) {
        for (BuildMenuBlueprint blueprint : blueprints) {
            if (blueprint.id == id) {
                return blueprint;
            }
        }
        return null;
    }
}