package BuildMenu.modclass.ui;

import java.util.Base64;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import necesse.engine.GlobalData;
import necesse.engine.state.MainGame;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.gameTexture.GameTexture;

public class BuildMenuBlueprintPreviewForm extends Form {

    private static BuildMenuBlueprintPreviewForm instance;

    private static final int SIZE = 400;
    private static final int PAD = 10;
    private static final int PREVIEW_AREA = SIZE - PAD * 2;

    private final BuildMenuBlueprintPreviewComponent previewComponent;
    private FormLabel infoLabel;

    private BuildMenuBlueprintPreviewForm() {
        super("buildMenuBlueprintPreview", SIZE, SIZE);
        this.drawBase = true;
        this.previewComponent = this.addComponent(
                new BuildMenuBlueprintPreviewComponent(PAD, PAD, PREVIEW_AREA, PREVIEW_AREA));
    }

    private void showBlueprint(BuildMenuBlueprint blueprint) {
        if (this.infoLabel != null) {
            this.removeComponent(this.infoLabel);
            this.infoLabel = null;
        }
        if (blueprint == null || blueprint.previewImage == null || blueprint.previewImage.isEmpty()) {
            this.previewComponent.setTexture(null);
            this.infoLabel = this.addComponent(new FormLabel("No preview", new FontOptions(14), -1, PAD, SIZE / 2));
            return;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(blueprint.previewImage);
            GameTexture texture = new GameTexture("bpPreview" + blueprint.id, bytes);
            this.previewComponent.setTexture(texture);
        } catch (Exception ex) {
            this.previewComponent.setTexture(null);
            this.infoLabel = this.addComponent(new FormLabel("Preview error", new FontOptions(14), -1, PAD, SIZE / 2));
        }
    }

    public static void update(BuildMenuBlueprint blueprint) {
        BuildMenuBlueprintPreviewForm.ensureInstance();
        if (instance == null) {
            return;
        }
        instance.showBlueprint(blueprint);
    }

    public static void setPositionRightOf(Form other) {
        BuildMenuBlueprintPreviewForm.ensureInstance();
        if (instance == null) {
            return;
        }
        instance.setPosition(other.getX() + other.getWidth() + PAD, other.getY());
    }

    public static void show() {
        BuildMenuBlueprintPreviewForm.ensureInstance();
        if (instance != null) {
            instance.setHidden(false);
        }
    }

    public static void hide() {
        if (instance != null) {
            instance.setHidden(true);
        }
    }

    private static void ensureInstance() {
        if (instance != null) {
            return;
        }
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        instance = new BuildMenuBlueprintPreviewForm();
        mg.formManager.addComponent(instance);
        instance.setHidden(true);
    }

    public static void destroy() {
        if (instance == null) {
            return;
        }
        if (GlobalData.getCurrentState() instanceof MainGame) {
            ((MainGame) GlobalData.getCurrentState()).formManager.removeComponent(instance);
        }
        instance = null;
    }
}