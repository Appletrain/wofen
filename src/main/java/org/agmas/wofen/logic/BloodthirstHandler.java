package org.agmas.wofen.logic;

import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnPlayerKilledPlayerIdentifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.wofen.game.roles.killer.WofenRole;

/**
 * 嗜血：击杀玩家后刷新本角色全部技能冷却。
 * 只清技能冷却，不动物品冷却。
 */
public class BloodthirstHandler {

    public static void init() {
        OnPlayerKilledPlayerIdentifier.EVENT.register(BloodthirstHandler::onKill);
    }

    // 事件签名是 (victim, killer, reason)，之前参数名写反了：
    // 拿到的 killer 其实是死者，沃芬判定永远不成立，所以只有飞扑那条不走本事件的路径能清冷却。
    private static void onKill(ServerPlayer victim, ServerPlayer killer, ResourceLocation deathReason) {
        if (killer == null || victim == null || killer.level().isClientSide()) return;
        SREGameWorldComponent world = SREGameWorldComponent.KEY.get(killer.level());
        if (world.getRole(killer) != WofenRole.WOFEN) return;

        SREAbilityPlayerComponent ability = SREAbilityPlayerComponent.KEY.get(killer);
        if (RoleSkill.getDefinitions(WofenRole.WOFEN).isEmpty()) return;
        // setSkillCooldown 只改 skillStates 里的 state 并 sync，HUD 读的镜像字段
        // cooldown / charges / maxCharges 不会跟着动，条还是满的。
        // resetAllCooldowns 三个一起清再 sync，是唯一能真正刷新的入口。
        ability.resetAllCooldowns();
    }
}
