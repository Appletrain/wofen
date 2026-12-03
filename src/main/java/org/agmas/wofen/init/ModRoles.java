package org.agmas.wofen.init;

import org.agmas.wofen.game.roles.killer.WofenRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModRoles {
    private static final Logger LOGGER = LoggerFactory.getLogger("Wofen-Roles");

    public static void init() {
        WofenRole.init();
        LOGGER.info("Registered role: WOFEN={}", WofenRole.WOFEN_ID);
    }
}
