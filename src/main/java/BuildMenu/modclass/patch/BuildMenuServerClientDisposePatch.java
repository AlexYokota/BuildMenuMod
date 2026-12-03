package BuildMenu.modclass.patch;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.ServerClient;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = ServerClient.class, name = "dispose", arguments = {})
public class BuildMenuServerClientDisposePatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.This ServerClient client) {
        BuildMenuServerClientDisposePatchLogic.apply(client);
    }
}