package com.justinhollis;

/**
 * A local player identity with a stable ID and editable display name.
 */
public final class PlayerProfile {
    private final String id;
    private final String name;

    PlayerProfile(String id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * Gets the stable profile identifier.
     *
     * @return the profile identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Gets the profile's display name.
     *
     * @return the display name
     */
    public String getName() {
        return name;
    }
}
