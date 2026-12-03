package BuildMenu.modclass.patch;

import java.awt.Color;
import BuildMenu.modclass.BuildMenuControls;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.ui.BuildMenuBlueprintForm;
import BuildMenu.modclass.ui.BuildMenuBlueprintImportForm;
import BuildMenu.modclass.ui.BuildMenuBlueprintItemImportForm;
import BuildMenu.modclass.ui.BuildMenuBlueprintPreviewForm;
import BuildMenu.modclass.util.BuildMenuBlueprintClientCache;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockClientUtil;
import necesse.engine.localization.message.GameMessageBuilder;
import necesse.engine.localization.message.LocalMessage;
import necesse.gfx.forms.MainGameFormManager;
import necesse.gfx.forms.components.FormButton;
import necesse.gfx.forms.components.FormContentIconButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.ui.ButtonColor;
import necesse.gfx.ui.ButtonTexture;
import java.util.ArrayList;

public class BuildingMenuHudPatchLogic {

    public static void apply(MainGameFormManager formManager) {
        BuildMenuReliabilityClientUtil.resetForNewSession();
        BuildMenuRecipeUnlockClientUtil.resetForNewSession();
        BuildMenuBlueprintClientCache.setBlueprints(new ArrayList<>());

        BuildMenuBlueprintForm.destroy();
        BuildMenuBlueprintPreviewForm.destroy();
        BuildMenuBlueprintImportForm.destroy();
        BuildMenuBlueprintItemImportForm.destroy();

        BuildingMenuForm menuForm = new BuildingMenuForm(formManager);
        formManager.addComponent(menuForm);
        menuForm.setHidden(true);

        GameMessageBuilder showMapTooltip = new GameMessageBuilder().append(BuildMenuControls.OPEN_BUILD_MENU.text);
        if (BuildMenuControls.OPEN_BUILD_MENU.getKey() != -1) {
            showMapTooltip.append("\n").append(new LocalMessage("ui", "hotkeytip", "hotkey", "[input=" + BuildMenuControls.OPEN_BUILD_MENU.id + "]"));
        }

        ButtonTexture quickbarIcon = new ButtonTexture(GameTexture.fromFile("buildmenu/buildmenu.png"), Color.WHITE);
        FormContentIconButton quickbarButton = new FormContentIconButton(
                0, 0, FormInputSize.SIZE_32, ButtonColor.BASE, quickbarIcon, showMapTooltip);
        quickbarButton.onClicked(e -> {
            ((FormButton) e.from).startCooldown(500);
            BuildingMenuForm.toggle();
        });
        formManager.rightQuickbar.addButton(quickbarButton);
    }
}