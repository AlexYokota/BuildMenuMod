package BuildMenu.modclass.patch;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.gfx.forms.MainGameFormManager;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = MainGameFormManager.class, name = "frameTick", arguments = {TickManager.class})
public class BuildingMenuHotkeyPatch {

    @Advice.OnMethodExit
    static void onExit() {
        BuildingMenuHotkeyPatchLogic.apply();
    }
}