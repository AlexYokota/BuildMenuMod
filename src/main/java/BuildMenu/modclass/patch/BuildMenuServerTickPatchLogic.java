package BuildMenu.modclass.patch;

import BuildMenu.modclass.sync.BuildMenuReliableDeliveryManager;
import BuildMenu.modclass.sync.BuildMenuStorageSyncManager;

public class BuildMenuServerTickPatchLogic {

    public static void apply() {
        BuildMenuReliableDeliveryManager.tick();
        BuildMenuStorageSyncManager.tick();
    }
}