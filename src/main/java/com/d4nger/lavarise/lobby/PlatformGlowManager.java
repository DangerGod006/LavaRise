package com.d4nger.lavarise.lobby;

import com.d4nger.lavarise.DGLavaRise;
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

import java.util.*;

public class PlatformGlowManager {
    private static final Color[] RAINBOW_COLORS = {
        Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME,
        Color.AQUA, Color.BLUE, Color.PURPLE, Color.FUCHSIA,
        Color.WHITE
    };

    private static final Map<Color, NamedTextColor> COLOR_MAP = new LinkedHashMap<>();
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

    private final DGLavaRise plugin;
    private final UniversalGlowManager universalGlow;
    private BukkitTask glowTask;
    private int currentPlatformIndex = 0;
    private int rainbowColorIndex = 0;
    private boolean running = false;
    private long switchIntervalTicks = 15L;
    private boolean enabled = true;
    private String colorMode = "rainbow";
    private Color fixedColor = Color.AQUA;
    private static final int PARTICLE_COUNT = 16;
    private static final double PARTICLE_RADIUS = 1.5;
    private static final float PARTICLE_SIZE = 1.2f;

    public PlatformGlowManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.universalGlow = new UniversalGlowManager(plugin);
        loadConfig();
    }

    public void loadConfig() {
        double sec = plugin.getConfig().getDouble("glow.switch-interval-seconds", 0.75);
        this.switchIntervalTicks = Math.max(1L, Math.round(sec * 20.0));
        this.enabled = plugin.getConfig().getBoolean("glow.enabled", true);
        this.colorMode = plugin.getConfig().getString("glow.color-mode", "rainbow");
        this.fixedColor = parseColor(plugin.getConfig().getString("glow.fixed-color", "aqua"));
    }

    public void start() {
        stop();
        if (!enabled) return;
        running = true;
        currentPlatformIndex = 0;
        rainbowColorIndex = 0;
        glowTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 0L, switchIntervalTicks);
    }

    public void stop() {
        running = false;
        if (glowTask != null) { glowTask.cancel(); glowTask = null; }
        // Use universal glow manager to remove all effects
        universalGlow.removeAllGlowEffects();
    }

    public boolean isRunning() { return running; }

    private void tick() {
        LobbyManager lobby = plugin.getLobbyManager();
        List<Integer> platformNums = getSortedPlatforms(lobby);
        if (platformNums.isEmpty()) return;
        if (currentPlatformIndex >= platformNums.size()) currentPlatformIndex = 0;
        int activePlatformNum = platformNums.get(currentPlatformIndex);
        Set<UUID> activePlayers = lobby.getPlayersOnPlatform(activePlatformNum);

        for (int i = 0; i < platformNums.size(); i++) {
            if (i == currentPlatformIndex) continue;
            for (UUID uuid : lobby.getPlayersOnPlatform(platformNums.get(i))) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null && p.isOnline()) universalGlow.removeGlow(p);
            }
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!lobby.isInLobby(p.getUniqueId())) universalGlow.removeGlow(p);
        }

        Color glowColor = resolveColor();
        ChatColor chatColor = UniversalGlowManager.colorToChatColor(glowColor);
        String teamName = "lr_glow_" + chatColor.name().toLowerCase();

        for (UUID uuid : activePlayers) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            applyGlow(p, teamName, chatColor, glowColor);
        }

        currentPlatformIndex = (currentPlatformIndex + 1) % platformNums.size();
        rainbowColorIndex = (rainbowColorIndex + 1) % RAINBOW_COLORS.length;
    }

    private void applyGlow(Player player, String teamName, ChatColor chatColor, Color dustColor) {
        // Apply glowing potion effect
        int duration = (int)(switchIntervalTicks + 10);
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, duration, 0, false, false), true);
        
        // Use universal glow system (works with TAB and all plugins)
        universalGlow.applyGlow(player, chatColor);
        
        // Spawn visual particles
        spawnParticleRing(player, dustColor);
    }

    private void removeGlow(Player player) {
        player.removePotionEffect(PotionEffectType.GLOWING);
        // Use universal glow system to remove
        universalGlow.removeGlow(player);
    }

    private void removeAllGlowEffects() {
        universalGlow.removeAllGlowEffects();
    }

    private void spawnParticleRing(Player player, Color dustColor) {
        Location center = player.getLocation().add(0, 1.0, 0);
        if (center.getWorld() == null) return;
        Particle.DustOptions dust = new Particle.DustOptions(dustColor, PARTICLE_SIZE);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            double angle = (2 * Math.PI * i) / PARTICLE_COUNT;
            double dx = PARTICLE_RADIUS * Math.cos(angle);
            double dy = Math.sin(angle * 2) * 0.3;
            double dz = PARTICLE_RADIUS * Math.sin(angle);
            center.getWorld().spawnParticle(Particle.DUST, center.clone().add(dx, dy, dz), 1, 0, 0, 0, 0, dust);
        }
    }

    private Color resolveColor() {
        return "rainbow".equalsIgnoreCase(colorMode) ? RAINBOW_COLORS[rainbowColorIndex % RAINBOW_COLORS.length] : fixedColor;
    }

    private NamedTextColor toNamedTextColor(Color c) {
        NamedTextColor exact = COLOR_MAP.get(c);
        if (exact != null) return exact;
        NamedTextColor best = NamedTextColor.WHITE;
        double bestDist = Double.MAX_VALUE;
        for (Map.Entry<Color, NamedTextColor> e : COLOR_MAP.entrySet()) {
            Color k = e.getKey();
            double dr = c.getRed() - k.getRed();
            double dg = c.getGreen() - k.getGreen();
            double db = c.getBlue() - k.getBlue();
            double d = dr * dr + dg * dg + db * db;
            if (d < bestDist) {
                bestDist = d;
                best = e.getValue();
            }
        }
        return best;
    }

    private Color parseColor(String name) {
        switch (name.toLowerCase()) {
            case "red": return Color.RED;
            case "orange": return Color.ORANGE;
            case "yellow": return Color.YELLOW;
            case "lime": case "green": return Color.LIME;
            case "cyan": case "aqua": return Color.AQUA;
            case "blue": return Color.BLUE;
            case "purple": return Color.PURPLE;
            case "magenta": case "pink": case "fuchsia": return Color.FUCHSIA;
            case "white": return Color.WHITE;
            case "black": return Color.BLACK;
            case "gray": case "grey": return Color.GRAY;
            case "dark_red": return Color.MAROON;
            case "dark_green": return Color.GREEN;
            case "dark_blue": return Color.NAVY;
            default: return Color.AQUA;
        }
    }

    private List<Integer> getSortedPlatforms(LobbyManager lobby) {
        List<Integer> nums = new ArrayList<>(lobby.getPositionNumbers());
        Collections.sort(nums);
        return nums;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) stop();
    }

    public void setColorMode(String mode) { this.colorMode = mode; }
    public void setFixedColor(Color color) { this.fixedColor = color; }
    public void setSwitchIntervalSeconds(double seconds) {
        this.switchIntervalTicks = Math.max(1L, Math.round(seconds * 20.0));
        plugin.getConfig().set("glow.switch-interval-seconds", seconds);
        plugin.saveConfig();
        if (running) { stop(); start(); }
    }

    public boolean isEnabled() { return enabled; }
    public String getColorMode() { return colorMode; }
    public double getSwitchSeconds() { return switchIntervalTicks / 20.0; }
    public Color getFixedColor() { return fixedColor; }
    public int getCurrentPlatform() { return currentPlatformIndex; }
}
