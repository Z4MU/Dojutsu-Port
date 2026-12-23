package com.zamu.dojutsu.client.render;

import net.minecraft.world.phys.Vec3;

/** Donde quedan la mano y el contorno del cuerpo de un jugador, en el mundo (F11/DJT-249). Puro. */
final class AttachmentAnchors {

    private static final double HAND_SIDE = 0.37D;
    private static final double HAND_FORWARD = 0.12D;
    private static final double HAND_HEIGHT = 0.72D;
    private static final double CROUCH_DROP = 0.15D;
    private static final double BODY_RADIUS = 0.45D;

    private AttachmentAnchors() {
    }

    /**
     * La mano, con el brazo colgando.
     *
     * @param bodyYaw giro del cuerpo en grados, no de la cabeza: el brazo sigue al cuerpo
     * @param side    1 para la derecha, -1 para la izquierda
     */
    static Vec3 hand(Vec3 feet, float bodyYaw, boolean crouching, int side) {
        double yaw = Math.toRadians(bodyYaw);
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = -forwardZ;
        double rightZ = forwardX;
        return new Vec3(feet.x + rightX * HAND_SIDE * side + forwardX * HAND_FORWARD,
                feet.y + HAND_HEIGHT - (crouching ? CROUCH_DROP : 0.0D),
                feet.z + rightZ * HAND_SIDE * side + forwardZ * HAND_FORWARD);
    }

    /** Un punto del contorno del cuerpo. */
    static Vec3 around(Vec3 feet, double angle, double height) {
        return new Vec3(feet.x + Math.cos(angle) * BODY_RADIUS, feet.y + height,
                feet.z + Math.sin(angle) * BODY_RADIUS);
    }
}
