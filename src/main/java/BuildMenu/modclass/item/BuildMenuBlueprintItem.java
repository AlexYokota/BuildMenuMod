package BuildMenu.modclass.item;

import BuildMenu.modclass.ui.BuildMenuBlueprintItemImportForm;
import necesse.engine.localization.Localization;
import necesse.engine.util.GameBlackboard;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.inventory.InventoryItem;
import necesse.inventory.container.Container;
import necesse.inventory.container.ContainerActionResult;
import necesse.inventory.container.slots.ContainerSlot;
import necesse.inventory.item.Item;
import necesse.level.maps.Level;
import java.util.function.Supplier;

public class BuildMenuBlueprintItem extends Item {

    public static final String GND_SCRIPT_KEY = "buildMenuBlueprintScript";
    public static final String GND_PREVIEW_KEY = "buildMenuBlueprintPreview";
    public static final String GND_NAME_KEY = "buildMenuBlueprintName";
    public static final String GND_PREVIEW_CHUNK_COUNT_KEY = "buildMenuBlueprintPreviewChunks";
    private static final int PREVIEW_CHUNK_SIZE = 30000;

    public BuildMenuBlueprintItem() {
        super(1);
    }

    public static void writePreviewImage(InventoryItem item, String previewImage) {
        if (previewImage == null || previewImage.isEmpty()) {
            return;
        }
        int chunkCount = (previewImage.length() + PREVIEW_CHUNK_SIZE - 1) / PREVIEW_CHUNK_SIZE;
        item.getGndData().setString(GND_PREVIEW_CHUNK_COUNT_KEY, String.valueOf(chunkCount));
        for (int i = 0; i < chunkCount; ++i) {
            int start = i * PREVIEW_CHUNK_SIZE;
            int end = Math.min(previewImage.length(), start + PREVIEW_CHUNK_SIZE);
            item.getGndData().setString(GND_PREVIEW_KEY + "_" + i, previewImage.substring(start, end));
        }
    }

    public static String readPreviewImage(InventoryItem item) {
        String countStr = item.getGndData().getString(GND_PREVIEW_CHUNK_COUNT_KEY, "");
        if (countStr.isEmpty()) {
            return item.getGndData().getString(GND_PREVIEW_KEY, "");
        }
        int chunkCount;
        try {
            chunkCount = Integer.parseInt(countStr);
        } catch (NumberFormatException ex) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < chunkCount; ++i) {
            builder.append(item.getGndData().getString(GND_PREVIEW_KEY + "_" + i, ""));
        }
        return builder.toString();
    }

    @Override
    public ListGameTooltips getTooltips(InventoryItem item, PlayerMob perspective, GameBlackboard blackboard) {
        ListGameTooltips tooltips = super.getTooltips(item, perspective, blackboard);
        String name = item.getGndData().getString(GND_NAME_KEY, "");
        if (!name.isEmpty()) {
            tooltips.add(name);
        }
        tooltips.add(Localization.translate("itemtooltip", "buildmenublueprintitemtip"));
        tooltips.add(Localization.translate("itemtooltip", "rclickinvopentip"));
        return tooltips;
    }

    @Override
    public Supplier<ContainerActionResult> getInventoryRightClickAction(Container container, InventoryItem item, int slotIndex, ContainerSlot slot) {
        return () -> {
            if (container.getClient().isServer()) {
                return new ContainerActionResult(-2075615432);
            }
            String script = item.getGndData().getString(GND_SCRIPT_KEY, null);
            if (script == null || script.isEmpty()) {
                return new ContainerActionResult(0);
            }
            String previewImage = BuildMenuBlueprintItem.readPreviewImage(item);
            String desiredName = item.getGndData().getString(GND_NAME_KEY, "");
            BuildMenuBlueprintItemImportForm.show(script, previewImage, desiredName);
            return new ContainerActionResult(-2075615432);
        };
    }

    @Override
    public boolean isPlaceable() {
        return false;
    }

    @Override
    public boolean canCombineItem(Level level, PlayerMob player, InventoryItem me, InventoryItem them, String purpose) {
        return false;
    }

    @Override
    public void loadTextures() {
        this.itemTexture = GameTexture.fromFile("items/buildmenublueprintitem");
        this.holdTexture = GameTexture.fromFile("items/buildmenublueprintitem");
        this.attackTexture = GameTexture.fromFile("items/buildmenublueprintitem");
    }
}