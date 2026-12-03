package BuildMenu.modclass.config;

import java.io.File;
import necesse.engine.GlobalData;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;

public class BuildMenuConfig {

    public static final boolean DEFAULT_SKIP_PROGRESSION = false;

    public static boolean skipProgression = DEFAULT_SKIP_PROGRESSION;

    private static File getConfigFile() {
        String userDataPath = GlobalData.appDataPath();
        File configDir = new File(userDataPath + "mods/BuildMenu");
        return new File(configDir, "config.txt");
    }

    public static void load() {
        try {
            File configFile = getConfigFile();
            if (configFile.exists()) {
                LoadData loadData = new LoadData(configFile);
                skipProgression = loadData.getBoolean("skipProgression", DEFAULT_SKIP_PROGRESSION);
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[BuildMenu] Failed to load config, using defaults: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            File configFile = getConfigFile();
            File configDir = configFile.getParentFile();
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            SaveData saveData = new SaveData("BuildMenuConfig");
            saveData.addBoolean("skipProgression", skipProgression,
                "When true, skips the workstation-unlock check and shows every recipe as unlocked. Default false. Linux users need to remove this comment for the config to load");
            saveData.saveScript(configFile);
        } catch (Exception e) {
            System.err.println("[BuildMenu] Failed to save config: " + e.getMessage());
        }
    }
}