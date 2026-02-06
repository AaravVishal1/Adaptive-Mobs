package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public interface MobAdapter {
    void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile);
    void reset(MobEntity mob);
    boolean canAdapt(MobEntity mob);
}
