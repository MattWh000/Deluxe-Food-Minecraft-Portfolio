package com.deluxefood.flavor;

public enum FlavorProfile {
    SWEET("Sweet"),
    SOUR("Sour"),
    SALTY("Salty"),
    BITTER("Bitter"),
    UMAMI("Umami");

    private final String displayName;

    FlavorProfile(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static FlavorProfile fromString(String name) {
        for (FlavorProfile profile : values()) {
            if (profile.name().equalsIgnoreCase(name)) {
                return profile;
            }
        }
        return SWEET; // Default fallback
    }
}
