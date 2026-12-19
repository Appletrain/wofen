package org.agmas.wofen;

import com.habitrain.core.api.role.v3.RoleBehaviorBootstrap;
import com.habitrain.core.api.role.v3.RoleBindings;
import com.habitrain.core.api.role.v3.definition.RoleDefinition;
import org.agmas.wofen.game.roles.killer.WofenRole;

public final class RoleProvider implements RoleBehaviorBootstrap {
    @Override public boolean requiresClient() { return true; }

    @Override
    public void register(RoleBindings registrar) {
        registrar.bind(WofenRole.WOFEN);
    }
}
