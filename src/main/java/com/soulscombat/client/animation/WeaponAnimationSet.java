package com.soulscombat.client.animation;

/**
 * The stance animations of one weapon category, loaded from
 * assets/&lt;ns&gt;/weapon_animations/&lt;name&gt;.json. Attack animations are named by the server moveset.
 */
public record WeaponAnimationSet(String itemTag, String idle, String walk, String run) {

    public WeaponAnimationSet {
        if (itemTag == null || idle == null || walk == null || run == null) {
            throw new IllegalArgumentException("need itemTag, idle, walk and run");
        }
    }

    public String animation(Stance stance) {
        return switch (stance) {
            case IDLE -> idle;
            case WALK -> walk;
            case RUN -> run;
            case NONE -> null;
        };
    }
}
