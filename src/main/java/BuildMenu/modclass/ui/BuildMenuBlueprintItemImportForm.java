package BuildMenu.modclass.ui;

import java.util.Base64;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintCreate;
import BuildMenu.modclass.util.BuildMenuBlueprintPreviewCacheUtil;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import necesse.engine.GlobalData;
import necesse.engine.network.client.Client;
import necesse.engine.state.MainGame;
import necesse.engine.window.WindowManager;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.ui.ButtonColor;
import necesse.level.maps.Level;

public class BuildMenuBlueprintItemImportForm extends Form {

    private static BuildMenuBlueprintItemImportForm instance;

    private static final int SIZE = 420;
    private static final int PAD = 10;
    private static final int PREVIEW_AREA = SIZE - PAD * 2;
    private static final int NAME_LABEL_HEIGHT = 20;
    private static final int BUTTON_ROW_HEIGHT = 24;
    private static final int FORM_HEIGHT = SIZE + NAME_LABEL_HEIGHT + BUTTON_ROW_HEIGHT + PAD * 2;

    private final BuildMenuBlueprintPreviewComponent previewComponent;
    private final FormTextButton importButton;
    private final FormTextButton cancelButton;
    private FormLabel nameLabel;

    private String pendingScript;
    private String pendingPreviewImage;
    private String pendingName;

    private BuildMenuBlueprintItemImportForm() {
        super("buildMenuBlueprintItemImport", SIZE, FORM_HEIGHT);
        this.drawBase = true;

        this.previewComponent = this.addComponent(
                new BuildMenuBlueprintPreviewComponent(PAD, PAD, PREVIEW_AREA, PREVIEW_AREA));

        int buttonW = (SIZE - PAD * 3) / 2;
        int buttonY = PAD + PREVIEW_AREA + NAME_LABEL_HEIGHT;

        this.importButton = this.addComponent(new FormTextButton(
                "Import", PAD, buttonY, buttonW, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.importButton.onClicked(e -> this.onImport());

        this.cancelButton = this.addComponent(new FormTextButton(
                "Cancel", PAD * 2 + buttonW, buttonY, buttonW, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.cancelButton.onClicked(e -> BuildMenuBlueprintItemImportForm.hide());
    }

    private void onImport() {
        if (this.pendingScript == null || this.pendingScript.isEmpty()) {
            BuildMenuBlueprintItemImportForm.hide();
            return;
        }
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            BuildMenuBlueprintItemImportForm.hide();
            return;
        }
        MainGame mainGame = (MainGame) GlobalData.getCurrentState();
        Client client = mainGame.getClient();
        Level level = client.getLevel();
        if (level == null) {
            BuildMenuBlueprintItemImportForm.hide();
            return;
        }

        String script = this.pendingScript;
        String previewImage = this.pendingPreviewImage;
        String desiredName = this.pendingName;

        if (!previewImage.isEmpty()) {
            BuildMenuBlueprintPreviewCacheUtil.put(BuildMenuBlueprintPreviewCacheUtil.hashScript(script), previewImage);
        }

        long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
        PacketBuildMenuBlueprintCreate createPacket = new PacketBuildMenuBlueprintCreate(requestID, script, desiredName, true, true);
        client.network.sendPacket(createPacket);
        String previewToUpload = previewImage;
        BuildMenuReliabilityClientUtil.trackRequest(requestID,
                () -> client.network.sendPacket(createPacket),
                blueprintID -> {
                    if (blueprintID > 0 && !previewToUpload.isEmpty()) {
                        BuildMenuReliabilityClientUtil.uploadPreview(level, (int) blueprintID, previewToUpload);
                    }
                },
                () -> client.chat.addMessage("[BuildMenu] Failed to import blueprint - the server did not respond. Please try again."));

        BuildMenuBlueprintItemImportForm.hide();
    }

    private void showInternal(String script, String previewImage, String name) {
        this.pendingScript = script;
        this.pendingPreviewImage = previewImage == null ? "" : previewImage;
        this.pendingName = name == null ? "" : name;

        if (this.nameLabel != null) {
            this.removeComponent(this.nameLabel);
            this.nameLabel = null;
        }
        String displayName = this.pendingName.isEmpty() ? "Unnamed Blueprint" : this.pendingName;
        this.nameLabel = this.addComponent(new FormLabel(displayName, new FontOptions(14), -1, PAD, PAD + PREVIEW_AREA + 4));

        if (!this.pendingPreviewImage.isEmpty()) {
            try {
                byte[] bytes = Base64.getDecoder().decode(this.pendingPreviewImage);
                String textureName = "bpItemImportPreview" + BuildMenuBlueprintPreviewCacheUtil.hashScript(script);
                GameTexture texture = new GameTexture(textureName, bytes);
                this.previewComponent.setTexture(texture);
            } catch (Exception ex) {
                this.previewComponent.setTexture(null);
            }
        } else {
            this.previewComponent.setTexture(null);
        }

        this.centerOnScreen();
        this.setHidden(false);
    }

    private void centerOnScreen() {
        int sw = WindowManager.getWindow().getHudWidth();
        int sh = WindowManager.getWindow().getHudHeight();
        this.setPosition((sw - SIZE) / 2, (sh - FORM_HEIGHT) / 2);
    }

    public static void show(String script, String previewImage, String name) {
        BuildMenuBlueprintItemImportForm.ensureInstance();
        if (instance == null) {
            return;
        }
        instance.showInternal(script, previewImage, name);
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
        instance = new BuildMenuBlueprintItemImportForm();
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