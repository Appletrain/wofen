package org.agmas.wofen.logic;

import io.wifi.starrailexpress.api.RoleSkill;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.game.roles.killer.WofenRole;

/**
 * 沃芬的两个技能：突袭、冲刺。
 *
 * 必须一次 register 传齐——RoleSkill.register 内部是 UNIFIED_SKILLS.put(roleId, List)，
 * 分两次调用会整个覆盖，只剩最后一个。
 */
public class WofenSkills {

    public static void init() {
        RoleSkill.register(WofenRole.WOFEN,
                RoleSkill.skill(Wofen.id("assault"), "skill.wofen.raid", AssaultHandler::activeUse)
                        .cooldownTicks(AssaultHandler.COOLDOWN_TICKS)
                        .showOnHud(true)
                        .build(),
                RoleSkill.skill(Wofen.id("dash"), "skill.wofen.dash", DashHandler::activeUse)
                        .cooldownTicks(DashHandler.COOLDOWN_TICKS)
                        .showOnHud(true)
                        .build());
    }
}
