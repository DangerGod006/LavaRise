package com.d4nger.lavarise.lobby;

import com.d4nger.lavarise.DGLavaRise;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/lobby/PlatformGlowManager.class */
public class PlatformGlowManager {
    private static final Color[] RAINBOW_COLORS = {Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA, Color.BLUE, Color.PURPLE, Color.FUCHSIA, Color.WHITE};
    private static final Map<Color, NamedTextColor> COLOR_MAP = new LinkedHashMap();
    private final DGLavaRise plugin;
    private final UniversalGlowManager universalGlow;
    private BukkitTask glowTask;
    private int currentPlatformIndex = 0;
    private int rainbowColorIndex = 0;
    private boolean running = false;
    private long switchIntervalTicks = 15;
    private boolean enabled = true;
    private String colorMode = "rainbow";
    private Color fixedColor = Color.AQUA;
    private static final int PARTICLE_COUNT = 16;
    private static final double PARTICLE_RADIUS = 1.5d;
    private static final float PARTICLE_SIZE = 1.2f;

    static {
        COLOR_MAP.put(Color.RED, NamedTextColor.RED);
        COLOR_MAP.put(Color.ORANGE, NamedTextColor.GOLD);
        COLOR_MAP.put(Color.YELLOW, NamedTextColor.YELLOW);
        COLOR_MAP.put(Color.LIME, NamedTextColor.GREEN);
        COLOR_MAP.put(Color.AQUA, NamedTextColor.AQUA);
        COLOR_MAP.put(Color.BLUE, NamedTextColor.BLUE);
        COLOR_MAP.put(Color.PURPLE, NamedTextColor.LIGHT_PURPLE);
        COLOR_MAP.put(Color.FUCHSIA, NamedTextColor.LIGHT_PURPLE);
        COLOR_MAP.put(Color.WHITE, NamedTextColor.WHITE);
        COLOR_MAP.put(Color.BLACK, NamedTextColor.BLACK);
        COLOR_MAP.put(Color.GRAY, NamedTextColor.GRAY);
        COLOR_MAP.put(Color.MAROON, NamedTextColor.DARK_RED);
        COLOR_MAP.put(Color.GREEN, NamedTextColor.DARK_GREEN);
        COLOR_MAP.put(Color.NAVY, NamedTextColor.DARK_BLUE);
        COLOR_MAP.put(Color.SILVER, NamedTextColor.GRAY);
        COLOR_MAP.put(Color.TEAL, NamedTextColor.DARK_AQUA);
    }

    public PlatformGlowManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.universalGlow = new UniversalGlowManager(plugin);
        loadConfig();
    }

    public void loadConfig() {
        double sec = this.plugin.getConfig().getDouble("glow.switch-interval-seconds", 0.75d);
        this.switchIntervalTicks = Math.max(1L, Math.round(sec * 20.0d));
        this.enabled = this.plugin.getConfig().getBoolean("glow.enabled", true);
        this.colorMode = this.plugin.getConfig().getString("glow.color-mode", "rainbow");
        this.fixedColor = parseColor(this.plugin.getConfig().getString("glow.fixed-color", "aqua"));
    }

    public void start() {
        stop();
        if (this.enabled) {
            this.running = true;
            this.currentPlatformIndex = 0;
            this.rainbowColorIndex = 0;
            this.glowTask = Bukkit.getScheduler().runTaskTimer(this.plugin, this::tick, 0L, this.switchIntervalTicks);
        }
    }

    public void stop() {
        this.running = false;
        if (this.glowTask != null) {
            this.glowTask.cancel();
            this.glowTask = null;
        }
        this.universalGlow.removeAllGlowEffects();
    }

    public boolean isRunning() {
        return this.running;
    }

    private void tick() {
        LobbyManager lobby = this.plugin.getLobbyManager();
        List<Integer> platformNums = getSortedPlatforms(lobby);
        if (platformNums.isEmpty()) {
            return;
        }
        if (this.currentPlatformIndex >= platformNums.size()) {
            this.currentPlatformIndex = 0;
        }
        int activePlatformNum = platformNums.get(this.currentPlatformIndex).intValue();
        Set<UUID> activePlayers = lobby.getPlayersOnPlatform(activePlatformNum);
        for (int i = 0; i < platformNums.size(); i++) {
            if (i != this.currentPlatformIndex) {
                for (UUID uuid : lobby.getPlayersOnPlatform(platformNums.get(i).intValue())) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p != null && p.isOnline()) {
                        this.universalGlow.removeGlow(p);
                    }
                }
            }
        }
        for (Player p2 : Bukkit.getOnlinePlayers()) {
            if (!lobby.isInLobby(p2.getUniqueId())) {
                this.universalGlow.removeGlow(p2);
            }
        }
        Color glowColor = resolveColor();
        ChatColor chatColor = UniversalGlowManager.colorToChatColor(glowColor);
        String teamName = "lr_glow_" + chatColor.name().toLowerCase();
        for (UUID uuid2 : activePlayers) {
            Player p3 = Bukkit.getPlayer(uuid2);
            if (p3 != null && p3.isOnline()) {
                applyGlow(p3, teamName, chatColor, glowColor);
            }
        }
        this.currentPlatformIndex = (this.currentPlatformIndex + 1) % platformNums.size();
        this.rainbowColorIndex = (this.rainbowColorIndex + 1) % RAINBOW_COLORS.length;
    }

    private void applyGlow(Player player, String teamName, ChatColor chatColor, Color dustColor) {
        int duration = (int) (this.switchIntervalTicks + 10);
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, duration, 0, false, false), true);
        this.universalGlow.applyGlow(player, chatColor);
        spawnParticleRing(player, dustColor);
    }

    private void removeGlow(Player player) {
        player.removePotionEffect(PotionEffectType.GLOWING);
        this.universalGlow.removeGlow(player);
    }

    private void removeAllGlowEffects() {
        this.universalGlow.removeAllGlowEffects();
    }

    private void spawnParticleRing(Player player, Color dustColor) {
        Location center = player.getLocation().add(0.0d, 1.0d, 0.0d);
        if (center.getWorld() == null) {
            return;
        }
        Particle.DustOptions dust = new Particle.DustOptions(dustColor, PARTICLE_SIZE);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            double angle = (6.283185307179586d * ((double) i)) / 16.0d;
            double dx = PARTICLE_RADIUS * Math.cos(angle);
            double dy = Math.sin(angle * 2.0d) * 0.3d;
            double dz = PARTICLE_RADIUS * Math.sin(angle);
            center.getWorld().spawnParticle(Particle.DUST, center.clone().add(dx, dy, dz), 1, 0.0d, 0.0d, 0.0d, 0.0d, dust);
        }
    }

    private Color resolveColor() {
        return "rainbow".equalsIgnoreCase(this.colorMode) ? RAINBOW_COLORS[this.rainbowColorIndex % RAINBOW_COLORS.length] : this.fixedColor;
    }

    private NamedTextColor toNamedTextColor(Color c) {
        NamedTextColor exact = COLOR_MAP.get(c);
        if (exact != null) {
            return exact;
        }
        NamedTextColor best = NamedTextColor.WHITE;
        double bestDist = Double.MAX_VALUE;
        for (Map.Entry<Color, NamedTextColor> e : COLOR_MAP.entrySet()) {
            Color k = e.getKey();
            double dr = c.getRed() - k.getRed();
            double dg = c.getGreen() - k.getGreen();
            double db = c.getBlue() - k.getBlue();
            double d = (dr * dr) + (dg * dg) + (db * db);
            if (d < bestDist) {
                bestDist = d;
                best = e.getValue();
            }
        }
        return best;
    }

    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private Color parseColor(String name) {
        String lowerCase = name.toLowerCase();
        byte b = -1;
        switch (lowerCase.hashCode()) {
            case -1852623997:
                if (lowerCase.equals("dark_blue")) {
                    b = 18;
                }
                break;
            case -1591987974:
                if (lowerCase.equals("dark_green")) {
                    b = 17;
                }
                break;
            case -1008851410:
                if (lowerCase.equals("orange")) {
                    b = 1;
                }
                break;
            case -976943172:
                if (lowerCase.equals("purple")) {
                    b = 8;
                }
                break;
            case -734239628:
                if (lowerCase.equals("yellow")) {
                    b = 2;
                }
                break;
            case -519653673:
                if (lowerCase.equals("fuchsia")) {
                    b = 11;
                }
                break;
            case 112785:
                if (lowerCase.equals("red")) {
                    b = 0;
                }
                break;
            case 3002044:
                if (lowerCase.equals("aqua")) {
                    b = 6;
                }
                break;
            case 3027034:
                if (lowerCase.equals("blue")) {
                    b = 7;
                }
                break;
            case 3068707:
                if (lowerCase.equals("cyan")) {
                    b = 5;
                }
                break;
            case 3181155:
                if (lowerCase.equals("gray")) {
                    b = 14;
                }
                break;
            case 3181279:
                if (lowerCase.equals("grey")) {
                    b = 15;
                }
                break;
            case 3321813:
                if (lowerCase.equals("lime")) {
                    b = 3;
                }
                break;
            case 3441014:
                if (lowerCase.equals("pink")) {
                    b = 10;
                }
                break;
            case 93818879:
                if (lowerCase.equals("black")) {
                    b = 13;
                }
                break;
            case 98619139:
                if (lowerCase.equals("green")) {
                    b = 4;
                }
                break;
            case 113101865:
                if (lowerCase.equals("white")) {
                    b = 12;
                }
                break;
            case 828922025:
                if (lowerCase.equals("magenta")) {
                    b = 9;
                }
                break;
            case 1741368392:
                if (lowerCase.equals("dark_red")) {
                    b = PARTICLE_COUNT;
                }
                break;
        }
        switch (b) {
            case 0:
                return Color.RED;
            case 1:
                return Color.ORANGE;
            case 2:
                return Color.YELLOW;
            case 3:
            case 4:
                return Color.LIME;
            case 5:
            case 6:
                return Color.AQUA;
            case 7:
                return Color.BLUE;
            case 8:
                return Color.PURPLE;
            case 9:
            case 10:
            case 11:
                return Color.FUCHSIA;
            case 12:
                return Color.WHITE;
            case 13:
                return Color.BLACK;
            case 14:
            case 15:
                return Color.GRAY;
            case PARTICLE_COUNT /* 16 */:
                return Color.MAROON;
            case 17:
                return Color.GREEN;
            case 18:
                return Color.NAVY;
            default:
                return Color.AQUA;
        }
    }

    private List<Integer> getSortedPlatforms(LobbyManager lobby) {
        List<Integer> nums = new ArrayList<>(lobby.getPositionNumbers());
        Collections.sort(nums);
        return nums;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            stop();
        }
    }

    public void setColorMode(String mode) {
        this.colorMode = mode;
    }

    public void setFixedColor(Color color) {
        this.fixedColor = color;
    }

    public void setSwitchIntervalSeconds(double seconds) {
        this.switchIntervalTicks = Math.max(1L, Math.round(seconds * 20.0d));
        this.plugin.getConfig().set("glow.switch-interval-seconds", Double.valueOf(seconds));
        this.plugin.saveConfig();
        if (this.running) {
            stop();
            start();
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public String getColorMode() {
        return this.colorMode;
    }

    public double getSwitchSeconds() {
        return this.switchIntervalTicks / 20.0d;
    }

    public Color getFixedColor() {
        return this.fixedColor;
    }

    public int getCurrentPlatform() {
        return this.currentPlatformIndex;
    }
}
