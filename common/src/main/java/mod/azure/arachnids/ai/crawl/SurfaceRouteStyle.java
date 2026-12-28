package mod.azure.arachnids.ai.crawl;

public record SurfaceRouteStyle(
    float floorCost,
    float wallCost,
    float lipCost,
    float dropCost
) {

    public static final SurfaceRouteStyle DIRECT = new SurfaceRouteStyle(1.0F, 1.1F, 2.0F, 3.0F);

    public static final SurfaceRouteStyle WALL = new SurfaceRouteStyle(1.35F, 0.7F, 2.0F, 16.0F);

    public float costOf(int face) {
        return switch (face) {
            case SurfaceFace.DOWN -> floorCost;
            case SurfaceFace.UP -> lipCost;
            default -> wallCost;
        };
    }

    public float cheapest() {
        return Math.min(floorCost, Math.min(wallCost, lipCost));
    }
}
