package BuildMenu.modclass.tool;

import BuildMenu.modclass.packet.PacketBuildMenuBlueprintCreate;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintScreenshot;
import BuildMenu.modclass.util.BuildMenuBlueprintPreviewCacheUtil;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import necesse.engine.GlobalData;
import necesse.engine.input.InputEvent;
import necesse.engine.localization.Localization;
import necesse.engine.state.MainGame;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.forms.presets.debug.tools.LevelSelectTilesGameTool;
import necesse.gfx.forms.presets.sidebar.SidebarComponent;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.ui.HUD;
import necesse.level.maps.Level;
import necesse.level.maps.presets.PresetCopyFilter;

public class BuildMenuCopyGameTool extends LevelSelectTilesGameTool {

    private final PresetCopyFilter filter = new PresetCopyFilter();
    private BuildMenuPresetFilterSidebarForm filterForm;
    private final BuildingMenuForm menuForm;
    private int selectionTilesWide;
    private int selectionTilesHigh;

    public BuildMenuCopyGameTool(BuildingMenuForm menuForm) {
        this.menuForm = menuForm;
        this.filter.acceptObjectEntities = false;
    }

    @Override
    public void init() {
        super.init();
        if (this.filterForm != null) {
            this.filterForm.invalidate();
        }
        if (GlobalData.getCurrentState() instanceof MainGame) {
            this.filterForm = new BuildMenuPresetFilterSidebarForm(
                    Localization.translate("title", "mjfiltertitle"), this.filter);
            ((MainGame) GlobalData.getCurrentState()).formManager.addSidebar((SidebarComponent) this.filterForm);
        }
    }

    @Override
    public Level getLevel() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return null;
        }
        return ((MainGame) GlobalData.getCurrentState()).getClient().getLevel();
    }

    @Override
    public void onTileSelection(int tileStartX, int tileStartY, int tileEndX, int tileEndY) {
        Level level = this.getLevel();
        if (level == null) {
            return;
        }
        int width = tileEndX - tileStartX + 1;
        int height = tileEndY - tileStartY + 1;
        BuildMenuBlueprintPreset preset = BuildMenuBlueprintPreset.copyFromLevel(level, tileStartX, tileStartY, width, height);
        preset.replaces();
        boolean acceptLiquids = this.filterForm != null && this.filterForm.shouldAcceptLiquids();
        if (!acceptLiquids) {
            preset.stripLiquidTiles();
        }
        boolean acceptNaturalTiles = this.filterForm != null && this.filterForm.shouldAcceptNaturalTiles();
        if (!acceptNaturalTiles) {
            preset.stripNaturalTerrainTiles();
        }
        String script = preset.getSaveData(this.filter).getScript();
        String previewImage = BuildMenuBlueprintScreenshot.capture(
                level, level.getClient().getPlayer(), tileStartX, tileStartY, tileEndX, tileEndY);
        if (!previewImage.isEmpty()) {
            BuildMenuBlueprintPreviewCacheUtil.put(BuildMenuBlueprintPreviewCacheUtil.hashScript(script), previewImage);
        }
        long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
        PacketBuildMenuBlueprintCreate createPacket = new PacketBuildMenuBlueprintCreate(requestID, script, "", false);
        level.getClient().network.sendPacket(createPacket);
        String previewToUpload = previewImage;
        BuildMenuReliabilityClientUtil.trackRequest(requestID,
                () -> level.getClient().network.sendPacket(createPacket),
                blueprintID -> {
                    if (blueprintID > 0 && !previewToUpload.isEmpty()) {
                        BuildMenuReliabilityClientUtil.uploadPreview(level, (int) blueprintID, previewToUpload);
                    }
                },
                () -> level.getClient().chat.addMessage("[BuildMenu] Failed to save blueprint - the server did not respond. Please try again."));
        BuildMenuToolUtil.endTools();
    }

    @Override
    public void drawTileSelection(GameCamera camera, PlayerMob perspective, int tileStartX, int tileStartY, int tileEndX, int tileEndY) {
        this.selectionTilesWide = tileEndX - tileStartX + 1;
        this.selectionTilesHigh = tileEndY - tileStartY + 1;
        Renderer.initQuadDraw((tileEndX - tileStartX + 1) * 32, (tileEndY - tileStartY + 1) * 32)
                .color(1.0f, 1.0f, 0.0f, 0.2f)
                .draw(camera.getTileDrawX(tileStartX), camera.getTileDrawY(tileStartY));
        HUD.tileBoundOptions(camera, tileStartX, tileStartY, tileEndX, tileEndY).draw();
    }

    @Override
    public void isCancelled() {
        super.isCancelled();
        this.cleanup();
    }

    @Override
    public void isCleared() {
        super.isCleared();
        this.cleanup();
    }

    private void cleanup() {
        if (this.filterForm != null) {
            this.filterForm.invalidate();
            this.filterForm = null;
        }
        this.menuForm.setHidden(false);
    }

    @Override
    public GameTooltips getTooltips() {
        if (!this.isSelecting()) {
            this.selectionTilesWide = 0;
            this.selectionTilesHigh = 0;
            return null;
        }
        if (this.selectionTilesWide <= 0 || this.selectionTilesHigh <= 0) {
            return null;
        }
        return BuildMenuToolUtil.createAreaSizeTooltip(0, 0, this.selectionTilesWide - 1, this.selectionTilesHigh - 1);
    }

    @Override
    public boolean inputEvent(InputEvent event) {
        return super.inputEvent(event);
    }
}