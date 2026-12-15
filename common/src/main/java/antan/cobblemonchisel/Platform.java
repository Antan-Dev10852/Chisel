package antan.cobblemonchisel;

public final class Platform {
    private static PlatformHooks hooks;

    private Platform() {
    }

    public static void set(PlatformHooks value) {
        hooks = value;
    }

    public static PlatformHooks get() {
        if (hooks == null) {
            throw new IllegalStateException("Platform hooks are not initialized");
        }
        return hooks;
    }
}
