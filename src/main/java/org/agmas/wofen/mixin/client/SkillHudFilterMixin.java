package org.agmas.wofen.mixin.client;

import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.agmas.wofen.game.roles.killer.WofenRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * HUD 的过滤条件只有 showOnHud 一个，所以两个技能会各画一行。
 * 这里把它改成「是不是当前选中的那个」，HUD 就永远只画一行；
 * 切换键换选中项，那一行跟着换名字与冷却。
 * 只对沃芬生效，其它角色原样放行。
 */
@Mixin(RoleSkill.Definition.class)
public class SkillHudFilterMixin {

    @Inject(method = "showOnHud", at = @At("HEAD"), cancellable = true)
    private void wofen$onlySelected(CallbackInfoReturnable<Boolean> cir) {
        RoleSkill.Definition self = (RoleSkill.Definition) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        Level lv = mc.level;
        if (p == null || lv == null) return;

        SREGameWorldComponent gw = SREGameWorldComponent.KEY.get(lv);
        if (!gw.isRole(p, WofenRole.WOFEN)) return;

        List<RoleSkill.Definition> sel = RoleSkill.getSelectableDefinitions(WofenRole.WOFEN);
        if (sel.isEmpty()) return;
        int idx = Math.floorMod(SREAbilityPlayerComponent.KEY.get(p).getSelectedSkill(), sel.size());
        cir.setReturnValue(sel.get(idx).id().equals(self.id()));
    }
}
