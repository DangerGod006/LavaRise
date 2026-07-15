package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.runtime.ObjectMethods;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/PersistentDataManager.class */
public class PersistentDataManager {
    private final DGLavaRise plugin;
    private final File dataFile;
    private FileConfiguration data;

    public PersistentDataManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "arena_data.yml");
        loadData();
    }

    public void loadData() {
        if (!this.dataFile.exists()) {
            this.plugin.saveResource("arena_data.yml", false);
        }
        this.data = YamlConfiguration.loadConfiguration(this.dataFile);
        this.plugin.getLogger().info("[PersistentData] Loaded arena data from disk.");
    }

    public void saveData() {
        try {
            this.data.save(this.dataFile);
        } catch (IOException e) {
            this.plugin.getLogger().log(Level.SEVERE, "[PersistentData] Failed to save data: " + e.getMessage(), (Throwable) e);
        }
    }

    public void saveArenaBounds(String worldName, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        this.data.set("arena.world", worldName);
        this.data.set("arena.minX", Integer.valueOf(minX));
        this.data.set("arena.maxX", Integer.valueOf(maxX));
        this.data.set("arena.minY", Integer.valueOf(minY));
        this.data.set("arena.maxY", Integer.valueOf(maxY));
        this.data.set("arena.minZ", Integer.valueOf(minZ));
        this.data.set("arena.maxZ", Integer.valueOf(maxZ));
        saveData();
    }

    public ArenaData loadArenaBounds() {
        if (!this.data.contains("arena.world")) {
            return null;
        }
        String worldName = this.data.getString("arena.world");
        int minX = this.data.getInt("arena.minX");
        int maxX = this.data.getInt("arena.maxX");
        int minY = this.data.getInt("arena.minY");
        int maxY = this.data.getInt("arena.maxY");
        int minZ = this.data.getInt("arena.minZ");
        int maxZ = this.data.getInt("arena.maxZ");
        return new ArenaData(worldName, minX, maxX, minY, maxY, minZ, maxZ);
    }

    public void saveBorderSelection(String worldName, int pos1X, int pos1Y, int pos1Z, int pos2X, int pos2Y, int pos2Z) {
        this.data.set("border.world", worldName);
        this.data.set("border.pos1X", Integer.valueOf(pos1X));
        this.data.set("border.pos1Y", Integer.valueOf(pos1Y));
        this.data.set("border.pos1Z", Integer.valueOf(pos1Z));
        this.data.set("border.pos2X", Integer.valueOf(pos2X));
        this.data.set("border.pos2Y", Integer.valueOf(pos2Y));
        this.data.set("border.pos2Z", Integer.valueOf(pos2Z));
        saveData();
    }

    public BorderData loadBorderSelection() {
        if (!this.data.contains("border.world")) {
            return null;
        }
        String worldName = this.data.getString("border.world");
        int pos1X = this.data.getInt("border.pos1X");
        int pos1Y = this.data.getInt("border.pos1Y");
        int pos1Z = this.data.getInt("border.pos1Z");
        int pos2X = this.data.getInt("border.pos2X");
        int pos2Y = this.data.getInt("border.pos2Y");
        int pos2Z = this.data.getInt("border.pos2Z");
        return new BorderData(worldName, pos1X, pos1Y, pos1Z, pos2X, pos2Y, pos2Z);
    }

    public void saveLavaWand(String worldName, double x, double y, double z) {
        this.data.set("lavawand.world", worldName);
        this.data.set("lavawand.x", Double.valueOf(x));
        this.data.set("lavawand.y", Double.valueOf(y));
        this.data.set("lavawand.z", Double.valueOf(z));
        saveData();
    }

    public LavaWandData loadLavaWand() {
        if (!this.data.contains("lavawand.world")) {
            return null;
        }
        String worldName = this.data.getString("lavawand.world");
        double x = this.data.getDouble("lavawand.x");
        double y = this.data.getDouble("lavawand.y");
        double z = this.data.getDouble("lavawand.z");
        return new LavaWandData(worldName, x, y, z);
    }

    public void saveCenterLocation(String worldName, double x, double y, double z, float yaw, float pitch) {
        this.data.set("center.world", worldName);
        this.data.set("center.x", Double.valueOf(x));
        this.data.set("center.y", Double.valueOf(y));
        this.data.set("center.z", Double.valueOf(z));
        this.data.set("center.yaw", Float.valueOf(yaw));
        this.data.set("center.pitch", Float.valueOf(pitch));
        saveData();
    }

    public Location loadCenterLocation() {
        World world;
        if (!this.data.contains("center.world") || (world = Bukkit.getWorld(this.data.getString("center.world"))) == null) {
            return null;
        }
        double x = this.data.getDouble("center.x");
        double y = this.data.getDouble("center.y");
        double z = this.data.getDouble("center.z");
        float yaw = (float) this.data.getDouble("center.yaw");
        float pitch = (float) this.data.getDouble("center.pitch");
        return new Location(world, x, y, z, yaw, pitch);
    }

    public void saveMergedWorld(String mainWorldName, String mergedWorldName) {
        this.data.set("merge.mainWorld", mainWorldName);
        this.data.set("merge.mergedWorld", mergedWorldName);
        saveData();
    }

    public MergeData loadMergedWorld() {
        if (!this.data.contains("merge.mainWorld")) {
            return null;
        }
        String mainWorld = this.data.getString("merge.mainWorld");
        String mergedWorld = this.data.getString("merge.mergedWorld");
        return new MergeData(mainWorld, mergedWorld);
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/PersistentDataManager$ArenaData.class */
    public static final class ArenaData extends Record {
        private final String worldName;
        private final int minX;
        private final int maxX;
        private final int minY;
        private final int maxY;
        private final int minZ;
        private final int maxZ;

        public ArenaData(String worldName, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
            this.worldName = worldName;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, ArenaData.class), ArenaData.class, "worldName;minX;maxX;minY;maxY;minZ;maxZ", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minX:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxX:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minY:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxY:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minZ:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxZ:I").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, ArenaData.class), ArenaData.class, "worldName;minX;maxX;minY;maxY;minZ;maxZ", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minX:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxX:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minY:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxY:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minZ:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxZ:I").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, ArenaData.class, Object.class), ArenaData.class, "worldName;minX;maxX;minY;maxY;minZ;maxZ", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minX:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxX:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minY:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxY:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->minZ:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$ArenaData;->maxZ:I").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public String worldName() {
            return this.worldName;
        }

        public int minX() {
            return this.minX;
        }

        public int maxX() {
            return this.maxX;
        }

        public int minY() {
            return this.minY;
        }

        public int maxY() {
            return this.maxY;
        }

        public int minZ() {
            return this.minZ;
        }

        public int maxZ() {
            return this.maxZ;
        }
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/PersistentDataManager$BorderData.class */
    public static final class BorderData extends Record {
        private final String worldName;
        private final int pos1X;
        private final int pos1Y;
        private final int pos1Z;
        private final int pos2X;
        private final int pos2Y;
        private final int pos2Z;

        public BorderData(String worldName, int pos1X, int pos1Y, int pos1Z, int pos2X, int pos2Y, int pos2Z) {
            this.worldName = worldName;
            this.pos1X = pos1X;
            this.pos1Y = pos1Y;
            this.pos1Z = pos1Z;
            this.pos2X = pos2X;
            this.pos2Y = pos2Y;
            this.pos2Z = pos2Z;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, BorderData.class), BorderData.class, "worldName;pos1X;pos1Y;pos1Z;pos2X;pos2Y;pos2Z", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1X:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1Y:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1Z:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2X:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2Y:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2Z:I").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, BorderData.class), BorderData.class, "worldName;pos1X;pos1Y;pos1Z;pos2X;pos2Y;pos2Z", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1X:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1Y:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1Z:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2X:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2Y:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2Z:I").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, BorderData.class, Object.class), BorderData.class, "worldName;pos1X;pos1Y;pos1Z;pos2X;pos2Y;pos2Z", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1X:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1Y:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos1Z:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2X:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2Y:I", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$BorderData;->pos2Z:I").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public String worldName() {
            return this.worldName;
        }

        public int pos1X() {
            return this.pos1X;
        }

        public int pos1Y() {
            return this.pos1Y;
        }

        public int pos1Z() {
            return this.pos1Z;
        }

        public int pos2X() {
            return this.pos2X;
        }

        public int pos2Y() {
            return this.pos2Y;
        }

        public int pos2Z() {
            return this.pos2Z;
        }
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/PersistentDataManager$LavaWandData.class */
    public static final class LavaWandData extends Record {
        private final String worldName;
        private final double x;
        private final double y;
        private final double z;

        public LavaWandData(String worldName, double x, double y, double z) {
            this.worldName = worldName;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, LavaWandData.class), LavaWandData.class, "worldName;x;y;z", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->x:D", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->y:D", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->z:D").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, LavaWandData.class), LavaWandData.class, "worldName;x;y;z", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->x:D", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->y:D", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->z:D").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, LavaWandData.class, Object.class), LavaWandData.class, "worldName;x;y;z", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->worldName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->x:D", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->y:D", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$LavaWandData;->z:D").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public String worldName() {
            return this.worldName;
        }

        public double x() {
            return this.x;
        }

        public double y() {
            return this.y;
        }

        public double z() {
            return this.z;
        }
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/PersistentDataManager$MergeData.class */
    public static final class MergeData extends Record {
        private final String mainWorld;
        private final String mergedWorld;

        public MergeData(String mainWorld, String mergedWorld) {
            this.mainWorld = mainWorld;
            this.mergedWorld = mergedWorld;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, MergeData.class), MergeData.class, "mainWorld;mergedWorld", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$MergeData;->mainWorld:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$MergeData;->mergedWorld:Ljava/lang/String;").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, MergeData.class), MergeData.class, "mainWorld;mergedWorld", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$MergeData;->mainWorld:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$MergeData;->mergedWorld:Ljava/lang/String;").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, MergeData.class, Object.class), MergeData.class, "mainWorld;mergedWorld", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$MergeData;->mainWorld:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/arena/PersistentDataManager$MergeData;->mergedWorld:Ljava/lang/String;").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public String mainWorld() {
            return this.mainWorld;
        }

        public String mergedWorld() {
            return this.mergedWorld;
        }
    }
}
