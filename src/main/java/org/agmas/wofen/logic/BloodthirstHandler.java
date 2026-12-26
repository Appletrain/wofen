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
        OnPlayerKilledPlayerIdentifier.CONFIRMED.register(BloodthirstHandler::onKill);
    }

    // 飞扑在服务端 tick 期间命中，此时技能冷却已写入。所有击杀统一在确认后刷新一次。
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
