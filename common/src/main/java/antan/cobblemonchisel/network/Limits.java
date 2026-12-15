package antan.cobblemonchisel.network;

import java.util.List;

public record Limits(
    float minScale,
    float maxScale,
    float horizontal,
    float minVertical,
    float maxVertical,
    int maxFrame,
    List<String> blacklist,
    List<String> pedestals
) {
}
