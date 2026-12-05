package com.burge.flowery.ability;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;

/**
 * Flowery's own damage types. Everything he does hurts through a type in this mod's
 * namespace instead of a vanilla one, so mobs that are scripted to ignore vanilla damage
 * still take the hit.
 */
public final class FloweryDamage {
    public static final ResourceKey<DamageType> JARONA = key("jarona");
    public static final ResourceKey<DamageType> MYSTERIOUS_WIND = key("mysterious_wind");
    public static final ResourceKey<DamageType> JA_PUMMEL = key("ja_pummel");
    public static final ResourceKey<DamageType> PRISM_BLOW = key("prism_blow");

    private FloweryDamage() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("flowery", name));
    }

    public static DamageSource jarona(ServerLevel level, Player attacker) {
        return of(level, JARONA, attacker);
    }

    public static DamageSource mysteriousWind(ServerLevel level, Player attacker) {
        return of(level, MYSTERIOUS_WIND, attacker);
    }

    public static DamageSource jaPummel(ServerLevel level, Player attacker) {
        return of(level, JA_PUMMEL, attacker);
    }

    public static DamageSource prismBlow(ServerLevel level, Player attacker) {
        return of(level, PRISM_BLOW, attacker);
    }

    private static DamageSource of(ServerLevel level, ResourceKey<DamageType> type, Player attacker) {
        try {
            Holder<DamageType> holder = level.registryAccess()
                    .registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(type);
            return new DamageSource(holder, attacker, attacker);
        } catch (RuntimeException missing) {
            // The datapack entry should always be there; never let a broken pack stop the attack.
            return level.damageSources().playerAttack(attacker);
        }
    }
}
