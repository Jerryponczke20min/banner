# BannerCreator 1.1.0 — Paper 1.21.4

Plugin for creating a configurable 3D banner display in the Minecraft world.

## Requirements
- Paper 1.21.4
- Java 21
- Gradle 8.10+ (or a compatible Gradle 9 release)

## Build
Open this folder in IntelliJ IDEA or VS Code with the Java/Gradle extensions, then run:

```bash
gradle build
```

The JAR will be created at `build/libs/BannerCreator-1.1.0.jar`.
Copy it into the server's `plugins/` directory and restart the server.

## Commands
- `/banner` — opens the editor.
- `/banneradmin` — opens the editor (requires admin permission).

## GUI
- Change the main title and subtitle (chat input; `anuluj` cancels).
- Choose the player name used for the head texture.
- Cycle through decorative head poses: standing, running, jumping, waving.
- Change primary/accent banner colors.
- Toggle particles.
- Scale the world model with simple `-` and `+` buttons (0.5x–3.0x, step 0.1).
- Place your 3D display model in front of you.
- Remove your own previously placed model.
- Receive a normal patterned banner item.

## Notes / honest limitations
The world model is built from Minecraft display entities: an ItemDisplay with the patterned banner, a PlayerHead ItemDisplay, and a TextDisplay for the title/subtitle. Scaling is applied to the display transformations. The head has simple motion/rotation and optional colored particles.

This is not a full animated player-skin renderer: Paper's standard API does not turn a username skin into a complete animated 3D body. The skin is shown as a player head; the selected pose animates that head as a decorative approximation. A full-body custom skin model would need a resource pack/model pipeline or a dependency such as a dedicated NPC/model plugin.

The model entities are tagged by owner UUID. Use the GUI's remove button before replacing a model. Settings are saved in `plugins/BannerCreator/config.yml`.
