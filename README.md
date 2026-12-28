# KORNG CLIENT V1.2

A lightweight client-side Fabric mod for Minecraft Java Edition 1.21.11 with a Lunar-inspired PvP HUD.

## Features
- FPS counter
- Left/right CPS counter
- Ping display
- XYZ coordinates
- Armor piece count
- WASD keystrokes
- Sprint status
- Held-item name and remaining durability percentage
- Custom gold four-part crosshair (first-person view)
- Per-feature HUD and crosshair toggles
- Draggable HUD panel with saved position
- Settings screen with automatic config saving

## Controls
- **Right Shift**: show/hide the HUD (also hides the custom crosshair)
- **Right Control**: open KORNG CLIENT settings / HUD editor
- In the editor, **left-click and drag the HUD panel** to reposition it.

Settings are saved to `.minecraft/config/korng-client.properties`.

## Requirements
- Minecraft Java Edition 1.21.11
- Java Development Kit 21
- Fabric Loader 0.18.1 or newer
- Fabric API 0.141.1+1.21.11
- Gradle 9.2 or newer (Loom 1.14 line)

## Build
1. Install JDK 21 and Gradle 9.2+.
2. Open a terminal in this project folder.
3. Run `gradle build`.
4. Find the mod JAR in `build/libs/` (choose the JAR without `-dev`).
5. Install Fabric Loader for Minecraft 1.21.11 and put the built JAR plus Fabric API in `.minecraft/mods/`.

This is a Fabric client mod, not a standalone launcher. The source has not been compiled in this environment; API compatibility should be verified by running the build.
