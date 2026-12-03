package BuildMenu.modclass.patch;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.Server;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = Server.class, name = "tick", arguments = {})
public class BuildMenuServerTickPatch {

    @Advice.OnMethodExit
    static void onExit() {
        BuildMenuServerTickPatchLogic.apply();
    }
}