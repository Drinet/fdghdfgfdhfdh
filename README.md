# AntiXray Minecraft Plugin

A Minecraft anti-xray plugin for version 1.21.1 that prevents xray resource packs from revealing ores through blocks. Works seamlessly with Paper's built-in anti-xray engine to provide complete xray protection without affecting normal gameplay.

## Features

- Prevents xray resource packs from revealing ores through blocks
- Supports all vanilla ores including diamonds, netherite, and more
- Zero gameplay impact - only prevents xray pack visibility
- Works with Paper's native anti-xray engine
- Admin commands for configuration management
- No block modifications or gameplay interference

## Installation

1. **Install on Paper Server**
   - This plugin works best on [Paper](https://papermc.io) 1.21.1 or later
   - Build the plugin: `mvn clean package`
   - Copy the JAR from `target/` to your `plugins/` folder

2. **Enable Paper's Anti-Xray**
   - Edit `paper-global.yml` in your server root
   - Add or modify this section:
     ```yaml
     anticheat:
       anti-xray:
         enabled: true
         engine-mode: 2
         max-block-height: 64
         update-radius: 2
         lava-obscures: true
         use-permission: false
     ```
   - Restart your server

## Supported Ores

- Coal, Copper, Iron, Gold, Redstone, Lapis, Diamond, Emerald (and deepslate variants)
- Nether Gold, Nether Quartz
- Ancient Debris (Netherite)

## Commands

- `/antixray reload` - Reload configuration
- `/antixray status` - View plugin status and setup info

## Permissions

- `antixray.admin` - Access to admin commands (default: op)

## How It Works

This plugin integrates with Paper's built-in anti-xray engine. When enabled in Paper's configuration, the engine:
- Detects when xray resource packs are being used
- Replaces hidden ore block data in chunk packets sent to clients
- Shows stone/deepslate instead of ores to xray users
- Only affects visual display - actual blocks remain unchanged
- Zero impact on mining, mining drops, or gameplay mechanics

## Troubleshooting

If xray still works:
1. Ensure you enabled anti-xray in `paper-global.yml` (not just the plugin)
2. Check that your server is running Paper (not Spigot)
3. Verify the `max-block-height` setting is appropriate for your world
4. Run `/antixray status` to confirm the plugin is loaded
