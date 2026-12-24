package com.noah.immortalstalker.system;

import com.noah.immortalstalker.entity.StalkerEntity;
import com.noah.immortalstalker.registry.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber
public class HuntManager {
    private static final Map<UUID, HuntState> STATES = new HashMap<>();

    private static class HuntState {
        int timer = 200;
        int round = 0;
        Phase phase = Phase.COUNTDOWN;
        UUID stalkerId;
    }

    private enum Phase { COUNTDOWN, HUNT, BREAK }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            STATES.put(player.getUUID(), new HuntState());
            player.sendSystemMessage(Component.literal("§4THE STALKER IS WAKING UP..."));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;

        HuntState state = STATES.computeIfAbsent(player.getUUID(), id -> new HuntState());
        if (--state.timer > 0) {
            if (state.timer % 20 == 0) {
                int seconds = state.timer / 20;
                if (state.phase == Phase.COUNTDOWN) {
                    player.displayClientMessage(Component.literal("§cHUNT BEGINS IN " + seconds), true);
                } else if (state.phase == Phase.HUNT) {
                    player.displayClientMessage(Component.literal("§4THE STALKER IS HUNTING  §7|  " + seconds + "s"), true);
                } else {
                    player.displayClientMessage(Component.literal("§7BREAK: " + seconds + "s"), true);
                }
            }
            return;
        }

        if (state.phase == Phase.COUNTDOWN) {
            beginHunt(player, state);
        } else if (state.phase == Phase.HUNT) {
            removeStalker(player, state);
            state.phase = Phase.BREAK;
            state.timer = 12 * 20;
            player.displayClientMessage(Component.literal("§aYOU SURVIVED.  §7ADAPTING..."), true);
        } else {
            beginHunt(player, state);
        }
    }

    private static void beginHunt(ServerPlayer player, HuntState state) {
        ServerLevel level = player.serverLevel();
        state.round++;
        removeStalker(player, state);

        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double x = player.getX() + Math.cos(angle) * 100.0D;
        double z = player.getZ() + Math.sin(angle) * 100.0D;
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int)x, (int)z);

        StalkerEntity stalker = ModEntities.STALKER.get().create(level);
        if (stalker != null) {
            stalker.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
            stalker.setAdaptation(state.round - 1);
            stalker.setTarget(player);
            level.addFreshEntity(stalker);
            state.stalkerId = stalker.getUUID();
        }

        state.phase = Phase.HUNT;
        state.timer = 40 * 20;
        player.displayClientMessage(Component.literal("§4THE HUNT HAS BEGUN."), true);
    }

    private static void removeStalker(ServerPlayer player, HuntState state) {
        if (state.stalkerId == null) return;
        Entity entity = player.serverLevel().getEntity(state.stalkerId);
        if (entity != null) entity.discard();
        state.stalkerId = null;
    }
}
