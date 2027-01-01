package net.flyingfishboots.movement;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.flyingfishboots.FlyingFishBootsMod;
import net.flyingfishboots.item.FlyingFishBoots;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class BootsMovement {
    // Feintuning
    private static final double SWIM_BOOST = 0.35;
    private static final double LAUNCH_UP = 0.65;
    private static final double LAUNCH_FORWARD = 0.55;
    private static final int COOLDOWN_TICKS = 12;
    private static final int MIN_DIVE_TICKS = 6;
    private static final int SURFACE_WINDOW_TICKS = 4;
    private static final int MAX_PROTECTION_TICKS = 100;

    private static final Identifier SWIM_MODIFIER =
            Identifier.fromNamespaceAndPath(FlyingFishBootsMod.MOD_ID, "swim_boost");
    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        double lastY;
        int diveTicks;
        int surfaceWindow;
        int cooldown;
        int airTicks;
        boolean protectedFall;
    }

    private BootsMovement() {
    }

    public static void tick(ServerPlayer player) {
        boolean wearing = FlyingFishBoots.matches(player.getItemBySlot(EquipmentSlot.FEET));
        updateSwimBoost(player, wearing);

        State state = STATES.computeIfAbsent(player.getUUID(), id -> {
            State created = new State();
            created.lastY = player.getY();
            return created;
        });
        double rise = player.getY() - state.lastY;
        state.lastY = player.getY();
        if (state.cooldown > 0) {
            state.cooldown--;
        }
        updateProtection(player, state);

        if (!wearing || !player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.getAbilities().flying || player.isFallFlying()) {
            state.diveTicks = 0;
            state.surfaceWindow = 0;
            return;
        }

        // Scharf wird das Katapult nur durch echtes Abtauchen, nicht durch Wellen
        if (player.isUnderWater()) {
            state.diveTicks++;
            state.surfaceWindow = 0;
            return;
        }
        if (state.diveTicks >= MIN_DIVE_TICKS) {
            state.surfaceWindow = SURFACE_WINDOW_TICKS;
        }
        state.diveTicks = 0;

        if (state.surfaceWindow > 0) {
            state.surfaceWindow--;
            boolean jumping = player.getLastClientInput().jump();
            boolean swimmingUp = rise > 0.08;
            if (state.cooldown == 0 && (swimmingUp || (jumping && rise > -0.05))) {
                launch(player, state);
            }
        }
    }

    private static void launch(ServerPlayer player, State state) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        player.setDeltaMovement(forward.x * LAUNCH_FORWARD, LAUNCH_UP, forward.z * LAUNCH_FORWARD);
        player.resetFallDistance();
        player.connection.send(new ClientboundSetEntityMotionPacket(player));

        state.surfaceWindow = 0;
        state.cooldown = COOLDOWN_TICKS;
        state.protectedFall = true;
        state.airTicks = 0;
    }

    private static void updateProtection(ServerPlayer player, State state) {
        if (!state.protectedFall) {
            return;
        }
        state.airTicks++;
        boolean landed = state.airTicks > 5 && (player.onGround() || player.isInWater());
        if (landed || player.isFallFlying() || state.airTicks > MAX_PROTECTION_TICKS) {
            state.protectedFall = false;
        }
    }

    private static void updateSwimBoost(ServerPlayer player, boolean wearing) {
        AttributeInstance attribute = player.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (attribute == null) {
            return;
        }
        if (!wearing) {
            attribute.removeModifier(SWIM_MODIFIER);
        } else if (!attribute.hasModifier(SWIM_MODIFIER)) {
            attribute.addTransientModifier(new AttributeModifier(
                    SWIM_MODIFIER, SWIM_BOOST, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static boolean isFallProtected(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state != null && state.protectedFall;
    }

    public static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }
}
