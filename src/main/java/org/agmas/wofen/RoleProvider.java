package org.agmas.wofen;

import com.habitrain.core.api.role.v2.RoleExtensionEntrypoint;
import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import org.agmas.wofen.game.roles.killer.WofenRole;

public final class RoleProvider implements RoleExtensionEntrypoint {
    @Override public boolean requiresClient() { return true; }

    @Override
    public void register(RoleExtensionRegistrar registrar) {
        registrar.add(RoleDefinition.fromRole(WofenRole.WOFEN));
    }
}
