package com.burge.flowery.ability;

import com.burge.flowery.FloweryMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Flowery does not get hungry: the hunger bar is kept below the point where vanilla would regenerate
 * health and is never drawn, and eating a food heals the health the food would have restored as
 * hunger instead.
 */
@EventBusSubscriber(modid = FloweryMod.MODID)
public final class FloweryHunger {
    /**
     * The food level the bar is pinned at. It is low enough that natural regeneration never starts
     * and high enough that sprinting, and so Fast Run, keeps working.
     */
    private static final int FOOD_LEVEL = 10;

    private FloweryHunger() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        FoodData food = player.getFoodData();
        if (food.getFoodLevel() != FOOD_LEVEL) {
            food.setFoodLevel(FOOD_LEVEL);
        }
        if (food.getSaturationLevel() != 0.0F) {
            food.setSaturation(0.0F);
        }
        if (food.getExhaustionLevel() != 0.0F) {
            food.setExhaustion(0.0F);
        }
    }

    /** A food heals its nutrition straight to the player's health instead of topping up hunger. */
    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        FoodProperties food = event.getItem().get(DataComponents.FOOD);
        if (food == null || food.nutrition() <= 0) {
            return;
        }
        player.heal(food.nutrition());
    }
}
