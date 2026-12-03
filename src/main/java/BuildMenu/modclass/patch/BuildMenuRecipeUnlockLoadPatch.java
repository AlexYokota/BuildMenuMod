package BuildMenu.modclass.patch;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.save.LoadData;
import necesse.entity.mobs.PlayerMob;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = PlayerMob.class, name = "applyLoadData", arguments = {LoadData.class})
public class BuildMenuRecipeUnlockLoadPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.This PlayerMob player, @Advice.Argument(0) LoadData save) {
        BuildMenuRecipeUnlockLoadLogic.apply(player, save);
    }
}