package dev.potatodimensions.structure;

import java.util.UUID;

public final class RestaurantSite {
    public enum State { PLACING, READY, BOSS_PENDING, BOSS_ACTIVE, DEFEATED, FAILED }

    private final String id;
    private final String cityKey;
    private final UUID worldId;
    private final String worldName;
    private final int originChunkX;
    private final int originChunkZ;
    private final double cityMinX;
    private final double cityMinY;
    private final double cityMinZ;
    private final double cityMaxX;
    private final double cityMaxY;
    private final double cityMaxZ;
    private final int anchorX;
    private final int baseY;
    private final int anchorZ;
    private State state;
    private int placedBlocks;
    private boolean burgerConsumed;
    private UUID bossUuid;

    public RestaurantSite(String id, String cityKey, UUID worldId, String worldName,
                          int originChunkX, int originChunkZ,
                          double cityMinX, double cityMinY, double cityMinZ,
                          double cityMaxX, double cityMaxY, double cityMaxZ,
                          int anchorX, int baseY, int anchorZ,
                          State state, int placedBlocks, boolean burgerConsumed, UUID bossUuid) {
        this.id = id;
        this.cityKey = cityKey;
        this.worldId = worldId;
        this.worldName = worldName;
        this.originChunkX = originChunkX;
        this.originChunkZ = originChunkZ;
        this.cityMinX = cityMinX;
        this.cityMinY = cityMinY;
        this.cityMinZ = cityMinZ;
        this.cityMaxX = cityMaxX;
        this.cityMaxY = cityMaxY;
        this.cityMaxZ = cityMaxZ;
        this.anchorX = anchorX;
        this.baseY = baseY;
        this.anchorZ = anchorZ;
        this.state = state;
        this.placedBlocks = placedBlocks;
        this.burgerConsumed = burgerConsumed;
        this.bossUuid = bossUuid;
    }

    public String id() { return id; }
    public String cityKey() { return cityKey; }
    public UUID worldId() { return worldId; }
    public String worldName() { return worldName; }
    public int originChunkX() { return originChunkX; }
    public int originChunkZ() { return originChunkZ; }
    public double cityMinX() { return cityMinX; }
    public double cityMinY() { return cityMinY; }
    public double cityMinZ() { return cityMinZ; }
    public double cityMaxX() { return cityMaxX; }
    public double cityMaxY() { return cityMaxY; }
    public double cityMaxZ() { return cityMaxZ; }
    public int anchorX() { return anchorX; }
    public int baseY() { return baseY; }
    public int anchorZ() { return anchorZ; }
    public State state() { return state; }
    public int placedBlocks() { return placedBlocks; }
    public boolean burgerConsumed() { return burgerConsumed; }
    public UUID bossUuid() { return bossUuid; }
    public void setState(State state) { this.state = state; }
    public void setPlacedBlocks(int placedBlocks) { this.placedBlocks = placedBlocks; }
    public void setBurgerConsumed(boolean burgerConsumed) { this.burgerConsumed = burgerConsumed; }
    public void setBossUuid(UUID bossUuid) { this.bossUuid = bossUuid; }

    public String statusLabel() {
        return state.name().toLowerCase().replace('_', ' ');
    }
}
