# DG_LavaRise Scoreboard & TAB Plugin Integration Guide

## 📋 Overview

This guide explains how to use the scoreboard system with DG_LavaRise and TAB plugin.

---

## 🎯 Option 1: Use DG_LavaRise Built-in Scoreboard (Recommended)

**Best for:** Simple setup, no additional plugins needed

### Setup:
1. The scoreboard config is located at: `plugins/DG_LavaRise/scoreboard.yml`
2. **Currently disabled by default** - to enable it:
   ```yaml
   scoreboard:
     enabled: true  # Change from false to true
     update-interval-ticks: 10
   ```
3. Restart server or reload DG_LavaRise

### Features:
- ✅ Auto-detects PlaceholderAPI (if installed)
- ✅ Supports both `{built-in}` and `%lavarise_%` placeholders
- ✅ MiniMessage gradients
- ✅ Lightweight and fast
- ✅ No additional plugins required

---

## 🎯 Option 2: Use TAB Plugin Scoreboard

**Best for:** Advanced features, already using TAB plugin

### Setup:

#### Step 1: Install Required Plugins
- **TAB Plugin** (https://github.com/NEZNAMY/TAB)
- **PlaceholderAPI** (https://www.spigotmc.org/resources/6245/)
- **DG_LavaRise** (your plugin)

#### Step 2: Copy TAB Configuration
1. Go to your DG_LavaRise plugin folder
2. Find the file: `tab-config-example.yml`
3. **Copy the entire content** of this file
4. Go to `plugins/TAB/config.yml`
5. **Replace** the existing content with the copied content
6. Save the file

#### Step 3: Restart Server
```bash
# Stop server
stop

# Start server
# TAB will automatically load the new config
```

Or reload TAB:
```
/tab reload
```

### What You'll Get:

**Same design as DG_LavaRise scoreboard:**
```
 ════════════════════════════
  ☀ PlayerName
━━━━━━━━━━━━━━━━━━━━━━━━━━

  🌋 ʟᴀᴠᴀ ʟᴇᴠᴇʟ  120
  ⏱ ᴛɪᴍᴇ ʟᴇꜰᴛ   5m 30s
  ❤ ꜱᴜʀᴠɪᴠᴏʀꜱ  15
  ⚡ ʟᴀᴠᴀ ꜱᴘᴇᴇᴅ 1.5x
  📦 ɴᴇxᴛ ʟᴏᴏᴛ  2m 15s

━━━━━━━━━━━━━━━━━━━━━━━━━━

  🥇 Player1 » 10☠
  🥈 Player2 » 8☠
  🥉 Player3 » 5☠

  🗡 ʀɪꜱᴇ ᴏʀ ʙᴜʀɴ 🗡
```

---

## 🔧 Placeholders Behavior

### When Match is NOT Started:

| Placeholder | Shows |
|------------|-------|
| `%lavarise_lava_y%` | `0` |
| `%lavarise_time_remaining%` | `0m 0s` |
| `%lavarise_alive_count%` | `0` |
| `%lavarise_lava_speed%` | `1.0` |
| `%lavarise_loot_next%` | `N/A` |
| `%lavarise_rank1_name%` | `---` |
| `%lavarise_rank1_kills% | `` (empty) |
| `%lavarise_event_paused%` | `false` |

### When Match IS Started:

All placeholders will show real-time data:
- Lava level updates as lava rises
- Time counts down
- Alive players updates on death
- Speed increases over time
- Loot countdown timer
- Leaderboard updates with kills

---

## 🎨 Design Features

### Gradients Used:

1. **Title Gradient:**
   `#FF6B35 → #FF8C42 → #FFA64D → #FFD700 → #FFF176`
   (Orange to Gold)

2. **Player Name:**
   `#FFFFFF → #FFE0B2`
   (White to Light Orange)

3. **Lava Level:**
   `#FF3300 → #DD1100`
   (Red to Dark Red)

4. **Time Left:**
   `#FFEE44 → #FFDD00`
   (Yellow)

5. **Survivors:**
   `#66FF77 → #44DD55`
   (Green)

6. **Lava Speed:**
   `#FF9922 → #DD7700`
   (Orange)

7. **Next Loot:**
   `#66CCFF → #4499DD`
   (Blue)

8. **Rank Medals:**
   - 🥇 Gold: `#FFD700 → #FFC200`
   - 🥈 Silver: `#BDBDBD → #9E9E9E`
   - 🥉 Bronze: `#CD7F32 → #A0622A`

9. **Footer:**
   `#FF6B35 → #FFA64D → #FFD700 → #FFF176`
   (Full gradient)

### Divider Lines:
```
━━━━━━━━━━━━━━━━━━━━━━
```
With gradient: `#FF6B35 → #FFA64D → #FFD700 → #FFA64D → #FF6B35`

---

## ⚙️ Configuration Options

### DG_LavaRise Scoreboard (`scoreboard.yml`):

```yaml
scoreboard:
  enabled: false              # Enable/disable scoreboard
  update-interval-ticks: 10   # Update every 10 ticks (0.5 seconds)
  title: "..."                # Scoreboard title with gradients
  lines:                      # List of lines to display
    - "..."
  paused-line: "..."          # Shown when event is paused
  rank-empty: "..."           # Fallback for empty ranks
```

### TAB Plugin (`config.yml`):

```yaml
scoreboard:
  enabled: true               # Enable TAB scoreboard
  toggle-command: /sb         # Command to toggle
  remember-toggle-choice: false
  hidden-by-default: false
  delay-on-join-milliseconds: 0
  scoreboards:
    scoreboard-1.20.3+:       # For Minecraft 1.20.3+
      title: "..."
      lines:
        - "..."
    scoreboard:               # For older versions
      title: "..."
      lines:
        - "..."
```

---

## 🔄 Switching Between Scoreboards

### To use DG_LavaRise scoreboard:
1. Set `scoreboard.enabled: true` in `plugins/DG_LavaRise/scoreboard.yml`
2. Set `scoreboard.enabled: false` in `plugins/TAB/config.yml`
3. Reload both plugins

### To use TAB scoreboard:
1. Set `scoreboard.enabled: false` in `plugins/DG_LavaRise/scoreboard.yml`
2. Set `scoreboard.enabled: true` in `plugins/TAB/config.yml`
3. Reload both plugins

**⚠️ IMPORTANT:** Don't enable both at the same time! They will conflict.

---

## 📊 All Available Placeholders

### Built-in (DG_LavaRise only):
- `{player}` - Player name
- `{lava_y}` - Lava Y level
- `{time}` - Time remaining (Xm Xs)
- `{alive}` - Alive player count
- `{speed}` - Lava speed (number)
- `{loot_next}` - Next loot time
- `{rank1_name}`, `{rank1_kills}` - Top 1
- `{rank2_name}`, `{rank2_kills}` - Top 2
- `{rank3_name}`, `{rank3_kills}` - Top 3

### PlaceholderAPI (Works in both):
- `%lavarise_player_name%` - Player name
- `%lavarise_lava_y%` - Lava Y level
- `%lavarise_time_remaining%` - Time remaining
- `%lavarise_alive_count%` - Alive players
- `%lavarise_lava_speed%` - Lava speed
- `%lavarise_loot_next%` - Next loot time
- `%lavarise_rank1_name%`, `%lavarise_rank1_kills%` - Top 1
- `%lavarise_rank2_name%`, `%lavarise_rank2_kills%` - Top 2
- `%lavarise_rank3_name%`, `%lavarise_rank3_kills%` - Top 3
- `%lavarise_event_paused%` - Event paused status
- And 30+ more...

---

## 🐛 Troubleshooting

### Problem: Scoreboard not showing
**Solution:**
- Check if `enabled: true` in config
- Restart server
- Check console for errors

### Problem: Placeholders showing as `%lavarise_...%`
**Solution:**
- Install PlaceholderAPI plugin
- Restart server
- Check with `/papi list` to see if lavarise expansion is registered

### Problem: Gradients not working
**Solution:**
- For TAB: Ensure `minimessage-support: true` in TAB config
- For DG_LavaRise: Works automatically on 1.16.5+

### Problem: Both scoreboards showing
**Solution:**
- Disable one of them (see "Switching Between Scoreboards" section)

---

## 📝 Quick Reference

### Files Location:
- **DG_LavaRise Config:** `plugins/DG_LavaRise/scoreboard.yml`
- **TAB Config:** `plugins/TAB/config.yml`
- **TAB Example:** `plugins/DG_LavaRise/tab-config-example.yml`

### Commands:
- `/sb` - Toggle TAB scoreboard
- `/tab reload` - Reload TAB config
- `/lavarise reload` - Reload DG_LavaRise config

### Support:
- DG_LavaRise Issues: Check DG_LavaRise documentation
- TAB Issues: https://github.com/NEZNAMY/TAB/wiki
- PlaceholderAPI: https://github.com/PlaceholderAPI/PlaceholderAPI/wiki

---

## ✅ Checklist

Before using TAB scoreboard:
- [ ] TAB plugin installed
- [ ] PlaceholderAPI installed
- [ ] DG_LavaRise installed
- [ ] TAB config replaced with `tab-config-example.yml`
- [ ] Server restarted
- [ ] DG_LavaRise scoreboard disabled (if using TAB)
- [ ] TAB scoreboard enabled

---

**Enjoy your LAVA RISE scoreboard! 🌋🔥**
