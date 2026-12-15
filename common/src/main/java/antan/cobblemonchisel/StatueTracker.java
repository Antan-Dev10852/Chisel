package antan.cobblemonchisel;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

public final class StatueTracker {
    private static final Set<StatueBlockEntity> STATUES = new LinkedHashSet<>();

    private StatueTracker() {
    }

    public static void add(StatueBlockEntity entity) {
        STATUES.add(entity);
    }

    public static void remove(StatueBlockEntity entity) {
        STATUES.remove(entity);
    }

    public static Collection<StatueBlockEntity> all() {
        return STATUES;
    }

    public static int size() {
        return STATUES.size();
    }
}
