package BuildMenu.modclass.patch;

import BuildMenu.modclass.BuildMenuControls;
import BuildMenu.modclass.ui.BuildMenuBlueprintForm;
import BuildMenu.modclass.ui.BuildMenuBlueprintImportForm;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockClientUtil;
import necesse.engine.GlobalData;
import necesse.engine.state.MainGame;
import necesse.engine.window.WindowManager;
import necesse.level.maps.Level;

public class BuildingMenuHotkeyPatchLogic {

    private static final int ESCAPE_KEY = 256;

    public static void apply() {
        BuildMenuReliabilityClientUtil.tick();
        if (GlobalData.getCurrentState() instanceof MainGame) {
            Level level = ((MainGame) GlobalData.getCurrentState()).getClient().getLevel();
            if (level != null) {
                BuildMenuRecipeUnlockClientUtil.tick(level);
            }
        }
        if (BuildMenuControls.OPEN_BUILD_MENU != null && BuildMenuControls.OPEN_BUILD_MENU.isPressed()) {
            BuildingMenuForm.toggle();
        }
        if (BuildMenuControls.OPEN_BLUEPRINT_MENU != null && BuildMenuControls.OPEN_BLUEPRINT_MENU.isPressed()) {
            BuildMenuBlueprintForm.toggle();
        }
        BuildingMenuHotkeyPatchLogic.handleEscape();
    }

    private static void handleEscape() {
        if (!WindowManager.getWindow().isKeyDown(ESCAPE_KEY)) {
            return;
        }
        BuildingMenuForm buildForm = BuildingMenuForm.getActiveInstance();
        boolean buildOpen = buildForm != null && !buildForm.isHidden();
        boolean blueprintOpen = BuildMenuBlueprintForm.isOpen();
        boolean importOpen = BuildMenuBlueprintImportForm.isOpen();
        if (!buildOpen && !blueprintOpen && !importOpen) {
            return;
        }
        if (buildOpen) {
            buildForm.setHidden(true);
        }
        BuildMenuBlueprintForm.hide();
        BuildMenuBlueprintImportForm.hide();
    }
}