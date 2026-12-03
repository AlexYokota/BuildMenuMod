package BuildMenu.modclass.ui;

import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.blueprint.BuildMenuBlueprint;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintRecipe;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintDelete;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintExportToItem;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintListRequest;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintPreviewRequest;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintRename;
import BuildMenu.modclass.tool.BuildMenuToolUtil;
import BuildMenu.modclass.util.BuildMenuBlueprintClientCache;
import BuildMenu.modclass.util.BuildMenuBlueprintFileUtil;
import BuildMenu.modclass.util.BuildMenuBlueprintPreviewCacheUtil;
import necesse.engine.GlobalData;
import necesse.engine.state.MainGame;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.Form;
import necesse.gfx.forms.components.FormBreakLine;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.components.FormTextInput;
import necesse.gfx.forms.components.localComponents.FormLocalTextButton;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

public class BuildMenuBlueprintForm extends Form {

    private static BuildMenuBlueprintForm instance;

    private static final int FORM_WIDTH = 700;
    private static final int FORM_HEIGHT = 500;
    private static final int LIST_WIDTH = 170;
    private static final int LIST_ROW_HEIGHT = 24;
    private static final int PAD = 6;
    private static final int INGREDIENT_COLUMN_WIDTH = 170;
    private static final int INGREDIENT_ROW_HEIGHT = 18;
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int PANEL_GAP = 8;
    private static final int IMPORT_BUTTON_HEIGHT = 24;
    private static final int DIVIDER_HEIGHT = 5;

    static final String EXPORT_PREVIEW_LINE_PREFIX = "PREVIEW:";

    private final Form listPanel;
    private final Form detailPanel;
    private final Form detailControls;
    private final ArrayList<BuildMenuBlueprintListButton> listButtons = new ArrayList<>();
    private final ArrayList<FormLabel> ingredientLabels = new ArrayList<>();

    private final FormTextInput renameInput;
    private final FormLocalTextButton pasteButton;
    private final FormLocalTextButton exportButton;
    private final FormTextButton exportToItemButton;
    private final FormTextButton deleteButton;
    private final int ingredientsStartY;

    private int selectedID = -1;

    private BuildMenuBlueprintForm() {
        super("buildMenuBlueprints", FORM_WIDTH, FORM_HEIGHT);

        int detailX = PAD + LIST_WIDTH + PANEL_GAP;
        int detailWidth = FORM_WIDTH - detailX - PAD;

        this.listPanel = this.addComponent(new Form("bpList", LIST_WIDTH, FORM_HEIGHT - PAD * 2));
        this.listPanel.setPosition(PAD, PAD);
        this.listPanel.drawBase = true;

        FormTextButton importButton = this.listPanel.addComponent(new FormTextButton(
                "Import...", PAD, PAD, LIST_WIDTH - PAD * 2, FormInputSize.SIZE_24, ButtonColor.BASE));
        importButton.onClicked(e -> {
            this.setHidden(true);
            BuildMenuBlueprintPreviewForm.hide();
            BuildMenuBlueprintImportForm.show();
        });

        this.listPanel.addComponent(new FormBreakLine(
                FormBreakLine.ALIGN_BEGINNING, PAD, IMPORT_BUTTON_HEIGHT + PAD * 2, LIST_WIDTH - PAD * 2, true));

        this.detailPanel = this.addComponent(new Form("bpDetail", detailWidth, FORM_HEIGHT - PAD * 2));
        this.detailPanel.setPosition(detailX, PAD);
        this.detailPanel.drawBase = true;

        FormTextButton closeButton = this.detailPanel.addComponent(new FormTextButton(
                "X", detailWidth - CLOSE_BUTTON_SIZE - PAD, PAD, CLOSE_BUTTON_SIZE, FormInputSize.SIZE_20, ButtonColor.BASE));
        closeButton.onClicked(e -> BuildMenuBlueprintForm.hide());

        this.detailControls = this.detailPanel.addComponent(new Form("bpDetailControls", detailWidth, FORM_HEIGHT - PAD * 2));
        this.detailControls.setPosition(0, PAD);
        this.detailControls.drawBase = false;
        this.detailControls.shouldLimitDrawArea = false;

        int cy = 0;
        int renameInputWidth = detailWidth - PAD * 2 - CLOSE_BUTTON_SIZE - PAD;
        this.renameInput = this.detailControls.addComponent(
                new FormTextInput(PAD, cy, FormInputSize.SIZE_24, renameInputWidth, BuildMenuBlueprint.MAX_NAME_LENGTH));
        this.renameInput.rightClickToClear = true;
        this.renameInput.onSubmit(e -> this.onRename());
        cy += 40;

        int buttonW = (detailWidth - PAD * 3) / 2;

        this.pasteButton = this.detailControls.addComponent(
                new FormLocalTextButton("ui", "mjblueprintpastebutton", PAD, cy, buttonW, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.pasteButton.onClicked(e -> this.onPaste());

        this.exportButton = this.detailControls.addComponent(
                new FormLocalTextButton("ui", "mjblueprintexportbutton", PAD * 2 + buttonW, cy, buttonW, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.exportButton.onClicked(e -> this.onExport());
        cy += 30;

        this.exportToItemButton = this.detailControls.addComponent(
                new FormTextButton("Export to Item", PAD, cy, detailWidth - PAD * 2, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.exportToItemButton.onClicked(e -> this.onExportToItem());
        cy += 30;

        this.deleteButton = this.detailControls.addComponent(
                new FormTextButton("Delete", PAD, cy, detailWidth - PAD * 2, FormInputSize.SIZE_24, ButtonColor.BASE));
        this.deleteButton.onClicked(e -> this.onDelete());
        cy += 40;

        this.ingredientsStartY = cy;

        this.detailControls.setHidden(true);
    }

    private void rebuildList() {
        for (BuildMenuBlueprintListButton button : this.listButtons) {
            this.listPanel.removeComponent(button);
        }
        this.listButtons.clear();

        List<BuildMenuBlueprint> blueprints = BuildMenuBlueprintClientCache.getBlueprints();
        int y = PAD + IMPORT_BUTTON_HEIGHT + PAD * 2 + DIVIDER_HEIGHT + PAD;
        for (BuildMenuBlueprint blueprint : blueprints) {
            final int bid = blueprint.id;
            BuildMenuBlueprintListButton button = this.listPanel.addComponent(new BuildMenuBlueprintListButton(
                    blueprint.name, PAD, y, LIST_WIDTH - PAD * 2, FormInputSize.SIZE_24, ButtonColor.BASE));
            button.setSelected(this.selectedID == bid);
            button.onClicked(e -> this.selectBlueprint(bid));
            this.listButtons.add(button);
            y += LIST_ROW_HEIGHT;
        }
    }

    private void selectBlueprint(int id) {
        this.selectedID = id;
        BuildMenuBlueprint blueprint = BuildMenuBlueprintClientCache.getBlueprint(id);
        this.rebuildList();
        BuildMenuBlueprintPreviewForm.update(blueprint);
        if (blueprint == null) {
            this.detailControls.setHidden(true);
            this.rebuildIngredients(new ArrayList<>());
            return;
        }
        this.ensurePreviewAvailable(blueprint);
        this.detailControls.setHidden(false);
        this.renameInput.setText(blueprint.name);

        List<String> ingredientLines;
        try {
            BuildMenuBlueprintPreset preset = new BuildMenuBlueprintPreset(blueprint.script);
            MainGame mg = (MainGame) GlobalData.getCurrentState();
            PlayerMob player = mg == null ? null : mg.getClient().getPlayer();
            ingredientLines = player == null ? new ArrayList<>()
                    : BuildMenuBlueprintForm.buildIngredientLines(preset.recipe, player);
        } catch (Exception ex) {
            ingredientLines = new ArrayList<>();
            ingredientLines.add("Could not parse blueprint");
        }
        this.rebuildIngredients(ingredientLines);
    }

    private void ensurePreviewAvailable(BuildMenuBlueprint blueprint) {
        if (blueprint.previewImage != null && !blueprint.previewImage.isEmpty()) {
            return;
        }
        if (blueprint.script == null || blueprint.script.isEmpty()) {
            return;
        }
        String cached = BuildMenuBlueprintPreviewCacheUtil.get(BuildMenuBlueprintPreviewCacheUtil.hashScript(blueprint.script));
        if (cached != null) {
            blueprint.previewImage = cached;
            BuildMenuBlueprintPreviewForm.update(blueprint);
            return;
        }
        if (!blueprint.hasPreview) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        if (mg == null) {
            return;
        }
        mg.getClient().network.sendPacket(new PacketBuildMenuBlueprintPreviewRequest(blueprint.id));
    }

    private void rebuildIngredients(List<String> lines) {
        for (FormLabel label : this.ingredientLabels) {
            this.detailControls.removeComponent(label);
        }
        this.ingredientLabels.clear();

        if (lines.isEmpty()) {
            return;
        }

        int availableWidth = this.detailControls.getWidth() - PAD * 2;
        int columns = Math.max(1, Math.min(3, availableWidth / INGREDIENT_COLUMN_WIDTH));
        int columnWidth = availableWidth / columns;

        for (int i = 0; i < lines.size(); ++i) {
            int column = i % columns;
            int row = i / columns;
            int x = PAD + column * columnWidth;
            int y = this.ingredientsStartY + row * INGREDIENT_ROW_HEIGHT;
            FormLabel label = this.detailControls.addComponent(
                    new FormLabel(lines.get(i), new FontOptions(13), -1, x, y));
            this.ingredientLabels.add(label);
        }
    }

    private static List<String> buildIngredientLines(BuildMenuBlueprintRecipe recipe, PlayerMob player) {
        List<String> lines = new ArrayList<>();
        for (necesse.inventory.recipe.Ingredient ing : recipe.ingredients) {
            lines.add(ing.getDisplayName() + " x" + ing.getIngredientAmount());
        }
        if (recipe.requiresInfiniteWaterBucket) {
            lines.add("Infinite Water Bucket (required)");
        }
        if (lines.isEmpty()) {
            lines.add("No materials required");
        }
        return lines;
    }

    private void onRename() {
        if (this.selectedID == -1) {
            return;
        }
        String name = this.renameInput.getText().trim();
        if (name.isEmpty() || name.length() > BuildMenuBlueprint.MAX_NAME_LENGTH) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        if (mg == null) {
            return;
        }
        mg.getClient().network.sendPacket(new PacketBuildMenuBlueprintRename(this.selectedID, name));
    }

    private void onPaste() {
        if (this.selectedID == -1) {
            return;
        }
        BuildMenuBlueprint blueprint = BuildMenuBlueprintClientCache.getBlueprint(this.selectedID);
        if (blueprint == null || blueprint.script == null || blueprint.script.isEmpty()) {
            return;
        }
        this.setHidden(true);
        BuildMenuBlueprintPreviewForm.hide();
        BuildMenuToolUtil.startPasteTool(this.selectedID, blueprint.script);
    }

    private void onExport() {
        if (this.selectedID == -1) {
            return;
        }
        BuildMenuBlueprint blueprint = BuildMenuBlueprintClientCache.getBlueprint(this.selectedID);
        if (blueprint == null) {
            return;
        }
        String previewImage = blueprint.previewImage;
        if ((previewImage == null || previewImage.isEmpty()) && blueprint.script != null && !blueprint.script.isEmpty()) {
            String cached = BuildMenuBlueprintPreviewCacheUtil.get(BuildMenuBlueprintPreviewCacheUtil.hashScript(blueprint.script));
            if (cached != null) {
                previewImage = cached;
            }
        }
        try {
            File folder = BuildMenuBlueprintFileUtil.getBlueprintsFolder();
            File file = new File(folder, blueprint.name + ".txt");
            PrintWriter out = new PrintWriter(file);
            if (previewImage != null && !previewImage.isEmpty()) {
                out.println(BuildMenuBlueprintForm.EXPORT_PREVIEW_LINE_PREFIX + previewImage);
            }
            out.println(blueprint.script);
            out.close();
        } catch (Exception ex) {
        }
    }

    private void onExportToItem() {
        if (this.selectedID == -1) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        if (mg == null) {
            return;
        }
        mg.getClient().network.sendPacket(new PacketBuildMenuBlueprintExportToItem(this.selectedID));
    }

    private void onDelete() {
        if (this.selectedID == -1) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        if (mg == null) {
            return;
        }
        mg.getClient().network.sendPacket(new PacketBuildMenuBlueprintDelete(this.selectedID));
        this.selectedID = -1;
    }

    private void centerOnScreen() {
        int sw = WindowManager.getWindow().getHudWidth();
        int sh = WindowManager.getWindow().getHudHeight();
        this.setPosition((sw - FORM_WIDTH) / 2, (sh - FORM_HEIGHT) / 2);
    }

    public static void onSync() {
        if (instance == null) {
            return;
        }
        int prevSelected = instance.selectedID;
        if (prevSelected != -1 && BuildMenuBlueprintClientCache.getBlueprint(prevSelected) != null) {
            instance.selectBlueprint(prevSelected);
        } else {
            instance.selectedID = -1;
            instance.rebuildList();
            instance.detailControls.setHidden(true);
            instance.rebuildIngredients(new ArrayList<>());
            BuildMenuBlueprintPreviewForm.update(null);
        }
    }

    public static void onPreviewFetched(int blueprintID) {
        if (instance == null) {
            return;
        }
        if (instance.selectedID == blueprintID) {
            BuildMenuBlueprint blueprint = BuildMenuBlueprintClientCache.getBlueprint(blueprintID);
            BuildMenuBlueprintPreviewForm.update(blueprint);
        }
    }

    public static void hide() {
        if (instance != null) {
            instance.setHidden(true);
        }
        BuildMenuBlueprintPreviewForm.hide();
    }

    public static boolean isOpen() {
        return instance != null && !instance.isHidden();
    }

    public static void reopen() {
        if (instance == null) {
            return;
        }
        instance.setHidden(false);
        instance.centerOnScreen();
        BuildMenuBlueprintPreviewForm.setPositionRightOf(instance);
        BuildMenuBlueprintPreviewForm.show();
    }

    public static void show() {
        BuildMenuBlueprintForm.ensureInstance();
        if (instance == null) {
            return;
        }
        instance.setHidden(false);
        instance.centerOnScreen();
        BuildMenuBlueprintPreviewForm.setPositionRightOf(instance);
        BuildMenuBlueprintPreviewForm.show();
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        if (mg != null) {
            mg.getClient().network.sendPacket(new PacketBuildMenuBlueprintListRequest());
        }
    }

    public static void toggle() {
        BuildMenuBlueprintForm.ensureInstance();
        if (instance == null) {
            return;
        }
        if (instance.isHidden()) {
            BuildMenuBlueprintForm.show();
        } else {
            BuildMenuBlueprintForm.hide();
        }
    }

    public static void open(int blueprintID) {
        BuildMenuBlueprintForm.ensureInstance();
        if (instance == null) {
            return;
        }
        instance.setHidden(false);
        instance.centerOnScreen();
        BuildMenuBlueprintPreviewForm.setPositionRightOf(instance);
        BuildMenuBlueprintPreviewForm.show();
        instance.selectBlueprint(blueprintID);
    }

    public static void openAndSelect(int blueprintID) {
        BuildMenuBlueprintForm.open(blueprintID);
    }

    private static void ensureInstance() {
        if (instance != null) {
            return;
        }
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return;
        }
        MainGame mg = (MainGame) GlobalData.getCurrentState();
        instance = new BuildMenuBlueprintForm();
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