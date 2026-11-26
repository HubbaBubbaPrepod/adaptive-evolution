package dev.adaptiveevolution;

import java.util.UUID;

public interface WarehouseOwnership {
    void adaptiveEvolution$markWarehouse(UUID owner);

    boolean adaptiveEvolution$belongsTo(UUID owner);
}
