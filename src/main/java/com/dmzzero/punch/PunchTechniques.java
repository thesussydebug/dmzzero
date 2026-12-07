package com.dmzzero.punch;

import com.dmzzero.mixin.DmzDamageSourceAccess;
import com.dragonminez.common.init.MainDamageTypes;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import com.dragonminez.common.stats.techniques.StrikeAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import java.util.Locale;

final class PunchTechniques {
    private static final String STRIKE_MESSAGE = "strike_attack.";
    private static final String GENERIC = "generic";

    record Hit(String technique, String type) {
        static final Hit UNKNOWN = new Hit("", "");
    }

    private PunchTechniques() {
    }

    static Hit of(DamageSource source, ServerPlayer owner) {
        if (source == null) return Hit.UNKNOWN;
        Entity direct = source.getDirectEntity();
        AbstractKiProjectile projectile = direct instanceof AbstractKiProjectile p ? p : null;
        String message = source instanceof DmzDamageSourceAccess access ? String.valueOf(access.dmzzero$messageId()) : "";
        boolean strike = message.startsWith(STRIKE_MESSAGE) || MainDamageTypes.isStrikeAttackDamage(source);
        String id = strikeId(message);
        if (id == null && projectile != null && !strike) id = projectile.getTechniqueId();
        TechniqueData data = id == null || id.isEmpty() ? null : lookup(owner, id);
        String technique = data == null ? "" : PunchChampionMath.technique(data.getName());
        return new Hit(technique, type(strike || data instanceof StrikeAttackData, projectile, data));
    }

    private static String strikeId(String message) {
        if (!message.startsWith(STRIKE_MESSAGE)) return null;
        String id = message.substring(STRIKE_MESSAGE.length());
        return GENERIC.equals(id) ? null : id;
    }

    private static String type(boolean strike, AbstractKiProjectile projectile, TechniqueData data) {
        if (strike) return "strike";
        if (projectile != null && projectile.getKiType() != null) return lower(projectile.getKiType().name());
        if (data instanceof KiAttackData ki && ki.getKiType() != null) return lower(ki.getKiType().name());
        return "ki";
    }

    private static TechniqueData lookup(ServerPlayer owner, String id) {
        StatsData stats = StatsProvider.get(StatsCapability.INSTANCE, owner).orElse(null);
        TechniqueData known = stats == null ? null : stats.getTechniques().getUnlockedTechniques().get(id);
        if (known != null) return known;
        TechniqueData ki = PredefinedTechniques.REGISTRY.get(id);
        return ki != null ? ki : PredefinedTechniques.STRIKE_REGISTRY.get(id);
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
