package BuildMenu.modclass.patch;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.save.SaveData;
import necesse.entity.mobs.PlayerMob;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = PlayerMob.class, name = "addSaveData", arguments = {SaveData.class})
public class BuildMenuBlueprintSavePatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.This PlayerMob player, @Advice.Argument(0) SaveData save) {
        BuildMenuBlueprintSaveLogic.apply(player, save);
    }
}