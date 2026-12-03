package BuildMenu;

import BuildMenu.modclass.BuildMenuControls;
import BuildMenu.modclass.config.BuildMenuConfig;
import BuildMenu.modclass.item.BuildMenuBlueprintItem;
import BuildMenu.modclass.packet.PacketBuildMenuTileDeleteRequest;
import BuildMenu.modclass.packet.PacketBuildMenuDeleteRequest;
import BuildMenu.modclass.packet.PacketBuildMenuMoveCancelRequest;
import BuildMenu.modclass.packet.PacketBuildMenuMoveCommitRequest;
import BuildMenu.modclass.packet.PacketBuildMenuMoveDragPickupRequest;
import BuildMenu.modclass.packet.PacketBuildMenuMoveDragPickupResponse;
import BuildMenu.modclass.packet.PacketBuildMenuPlaceRequest;
import BuildMenu.modclass.packet.PacketBuildMenuApplyBlueprint;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintCreate;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintCreateAck;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintDelete;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintExportToItem;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintListRequest;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintOpen;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintPreviewRequest;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintPreviewResponse;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintPreviewUpload;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintRename;
import BuildMenu.modclass.packet.PacketBuildMenuBlueprintSync;
import BuildMenu.modclass.packet.PacketBuildMenuDeliveryAck;
import BuildMenu.modclass.packet.PacketBuildMenuRequestAck;
import BuildMenu.modclass.packet.PacketBuildMenuRecipeUnlockRequest;
import BuildMenu.modclass.packet.PacketBuildMenuRecipeUnlockSync;
import BuildMenu.modclass.packet.PacketBuildMenuRecipeUnlockUpload;
import BuildMenu.modclass.packet.PacketBuildMenuStorageSubscribeRequest;
import BuildMenu.modclass.packet.PacketBuildMenuStorageUnsubscribeRequest;
import BuildMenu.modclass.packet.PacketBuildMenuStorageSnapshot;
import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.registries.PacketRegistry;
import necesse.inventory.item.Item;

@ModEntry
public class BuildingMenuMod {

    public void init() {
        BuildMenuControls.register();
        BuildMenuConfig.load();

        ItemRegistry.registerItem("buildmenublueprintitem", (Item) new BuildMenuBlueprintItem(), 1.0f, false);

        PacketRegistry.registerPacket(PacketBuildMenuPlaceRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuDeleteRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuTileDeleteRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuMoveDragPickupRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuMoveDragPickupResponse.class);
        PacketRegistry.registerPacket(PacketBuildMenuMoveCommitRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuMoveCancelRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuApplyBlueprint.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintCreate.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintDelete.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintListRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintOpen.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintRename.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintSync.class);
        PacketRegistry.registerPacket(PacketBuildMenuStorageSubscribeRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuStorageUnsubscribeRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuStorageSnapshot.class);
        PacketRegistry.registerPacket(PacketBuildMenuRequestAck.class);
        PacketRegistry.registerPacket(PacketBuildMenuDeliveryAck.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintCreateAck.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintPreviewUpload.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintPreviewRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintPreviewResponse.class);
        PacketRegistry.registerPacket(PacketBuildMenuRecipeUnlockRequest.class);
        PacketRegistry.registerPacket(PacketBuildMenuRecipeUnlockSync.class);
        PacketRegistry.registerPacket(PacketBuildMenuRecipeUnlockUpload.class);
        PacketRegistry.registerPacket(PacketBuildMenuBlueprintExportToItem.class);
    }

    public void initResources() {
    }

    public void postInit() {
    }
}