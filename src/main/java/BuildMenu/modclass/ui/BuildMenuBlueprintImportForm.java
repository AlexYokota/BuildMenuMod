package BuildMenu.modclass.ui;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintCreate;
import BuildMenu.modclass.util.BuildMenuBlueprintFileUtil;
import BuildMenu.modclass.util.BuildMenuBlueprintPreviewCacheUtil;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import necesse.engine.GlobalData;
import necesse.engine.state.MainGame;
import necesse.engine.window.WindowManager;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

public class BuildMenuBlueprintImportForm extends Form {

    private static BuildMenuBlueprintImportForm instance;

    private static final int FORM_WIDTH = 320;
    private static final int FORM_HEIGHT = 400;
    private static final int PAD = 6;
    private static final int ROW_HEIGHT = 24;
    private static final int CLOSE_BUTTON_SIZE = 20;

    private final Form listPanel;
    private final ArrayList<BuildMenuBlueprintListButton> fileButtons = new ArrayList<>();
    private final ArrayList<String> fileNames = new ArrayList<>();
    private final FormTextButton importButton;
    private final FormTextButton deleteButton;
    private FormLabel emptyLabel;

    private String selectedFileName;

    private BuildMenuBlueprintImportForm() {
        super("buildMenuBlueprintImport", FORM_WIDTH, FORM_HEIGHT);

        FormTextButton closeButton = this.addComponent(new FormTextButton(
                "X", FORM_WIDTH - CLOSE_BUTTON_SIZE - PAD, PAD, CLOSE_BUTTON_SIZE, FormInputSize.SIZE_20, ButtonColor.BASE));
        closeButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenuBlueprintForm.reopen();
        });

        this.listPanel = this.addComponent(new Form("bpImportList", FORM_WIDTH - PAD * 2, FORM_HEIGHT - CLOSE_BUTTON_SIZE - PAD * 3 - ROW_HEIGHT - PAD));
        this.listPanel.setPosition(PAD, PAD + CLOSE_BUTTON_SIZE + PAD);
        this.listPanel.drawBase = true;

        int buttonW = (FORM_WIDTH - PAD * 3) / 2;

        this.importButton = this.addComponent(new FormTextButton(
                "Import", PAD, FORM_HEIGHT - ROW_HEIGHT - PAD, buttonW, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.importButton.onClicked(e -> this.onImportSelected());
        this.importButton.setActive(false);

        this.deleteButton = this.addComponent(new FormTextButton(
                "Delete", PAD * 2 + buttonW, FORM_HEIGHT - ROW_HEIGHT - PAD, buttonW, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.deleteButton.onClicked(e -> this.onDeleteSelected());
        this.deleteButton.setActive(false);
    }

    private void rebuildList() {
        for (BuildMenuBlueprintListButton button : this.fileButtons) {
            this.listPanel.removeComponent(button);
        }
        this.fileButtons.clear();
        this.fileNames.clear();
        this.selectedFileName = null;
        this.importButton.setActive(false);
        this.deleteButton.setActive(false);
        if (this.emptyLabel != null) {
            this.listPanel.removeComponent(this.emptyLabel);
            this.emptyLabel = null;
        }

        File folder = BuildMenuBlueprintFileUtil.getBlueprintsFolder();
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".txt"));
        boolean hasFiles = files != null && files.length > 0;
        if (!hasFiles) {
            this.emptyLabel = this.listPanel.addComponent(new FormLabel(
                    "No exported blueprints found", new FontOptions(14), -1, PAD, PAD));
            return;
        }

        int y = PAD;
        for (File file : files) {
            String displayName = file.getName().substring(0, file.getName().length() - 4);
            final String fileName = displayName;
            BuildMenuBlueprintListButton button = this.listPanel.addComponent(new BuildMenuBlueprintListButton(
                    displayName, PAD, y, this.listPanel.getWidth() - PAD * 2, FormInputSize.SIZE_24, ButtonColor.BASE));
            button.onClicked(e -> this.selectFile(fileName));
            this.fileButtons.add(button);
            this.fileNames.add(fileName);
            y += ROW_HEIGHT;
        }
    }

    private void selectFile(String fileName) {
        this.selectedFileName = fileName;
        for (int i = 0; i < this.fileButtons.size(); ++i) {
            this.fileButtons.get(i).setSelected(this.fileNames.get(i).equals(fileName));
        }
        this.importButton.setActive(true);
        this.deleteButton.setActive(true);
    }

    private void onImportSelected() {
        if (this.selectedFileName == null) {
            return;
        }
        try {
            File folder = BuildMenuBlueprintFileUtil.getBlueprintsFolder();
            File file = new File(folder, this.selectedFileName + ".txt");
            if (!file.exists()) {
                return;
            }
            List<String> lines = BuildMenuBlueprintImportForm.readLines(file.getAbsolutePath());
            if (lines.isEmpty()) {
                return;
            }
            String previewImage = "";
            int scriptStartIndex = 0;
            if (lines.get(0).startsWith(BuildMenuBlueprintForm.EXPORT_PREVIEW_LINE_PREFIX)) {
                previewImage = lines.get(0).substring(BuildMenuBlueprintForm.EXPORT_PREVIEW_LINE_PREFIX.length());
                scriptStartIndex = 1;
            }
            StringBuilder scriptBuilder = new StringBuilder();
            for (int i = scriptStartIndex; i < lines.size(); ++i) {
                scriptBuilder.append(lines.get(i));
            }
            String script = scriptBuilder.toString();
            if (script.isEmpty()) {
                return;
            }
            MainGame mg = (MainGame) GlobalData.getCurrentState();
            if (mg == null) {
                return;
            }
            if (!previewImage.isEmpty()) {
                BuildMenuBlueprintPreviewCacheUtil.put(BuildMenuBlueprintPreviewCacheUtil.hashScript(script), previewImage);
            }
            long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
            PacketBuildMenuBlueprintCreate createPacket = new PacketBuildMenuBlueprintCreate(requestID, script, this.selectedFileName);
            mg.getClient().network.sendPacket(createPacket);
            String previewToUpload = previewImage;
            BuildMenuReliabilityClientUtil.trackRequest(requestID,
                    () -> mg.getClient().network.sendPacket(createPacket),
                    blueprintID -> {
                        if (blueprintID > 0 && !previewToUpload.isEmpty()) {
                            BuildMenuReliabilityClientUtil.uploadPreview(mg.getClient().getLevel(), (int) blueprintID, previewToUpload);
                        }
                    },
                    () -> mg.getClient().chat.addMessage("[BuildMenu] Failed to import blueprint - the server did not respond. Please try again."));
            this.setHidden(true);
            BuildMenuBlueprintForm.reopen();
        } catch (Exception ex) {
        }
    }

    private void onDeleteSelected() {
        if (this.selectedFileName == null) {
            return;
        }
        File folder = BuildMenuBlueprintFileUtil.getBlueprintsFolder();
        File file = new File(folder, this.selectedFileName + ".txt");
        file.delete();
        this.rebuildList();
    }

    private static List<String> readLines(String path) throws IOException {
        BufferedReader br = new BufferedReader(new FileReader(path));
        List<String> lines = new ArrayList<>();
        String line;
        while ((line = br.readLine()) != null) {
            lines.add(line);
        }
        br.close();
        return lines;
    }

    private void centerOnScreen() {
        int sw = WindowManager.getWindow().getHudWidth();
        int sh = WindowManager.getWindow().getHudHeight();
        this.setPosition((sw - FORM_WIDTH) / 2, (sh - FORM_HEIGHT) / 2);
    }

    public static void show() {
        BuildMenuBlueprintImportForm.ensureInstance();
        if (instance == null) {
            return;
        }
        instance.rebuildList();
        instance.setHidden(false);
        instance.centerOnScreen();
    }

    public static void hide() {
        if (instance != null) {
            instance.setHidden(true);
        }
    }

    public static boolean isOpen() {
        return instance != null && !instance.isHidden();
    }

    private static void ensureInstance() {
        if (instance != null) {
            return;
        }
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        instance = new BuildMenuBlueprintImportForm();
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