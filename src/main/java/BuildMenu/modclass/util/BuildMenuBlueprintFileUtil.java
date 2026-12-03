package BuildMenu.modclass.util;

import java.io.File;
import necesse.engine.GlobalData;

public class BuildMenuBlueprintFileUtil {

    public static File getBlueprintsFolder() {
        File folder = new File(GlobalData.appDataPath() + "blueprints");
        folder.mkdirs();
        return folder;
    }
}