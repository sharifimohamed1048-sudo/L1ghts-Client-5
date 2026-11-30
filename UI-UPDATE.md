# L1ghts Client UI Update

This update keeps the existing dashboard and navigation structure while refining the dark-violet Liquid Glass styling, reducing the maximum window footprint, adding a subtle violet frame glow, and improving hover/active button feedback. The Calculator panel is included as a dedicated navigation tab.

## Build

Use Java 25 and run:

```bash
./gradlew build -x test --no-daemon
```

The Minecraft font renderer is still used. A true Apple San Francisco font is not bundled. The glass appearance is simulated with translucent ARGB layers; Minecraft's GUI renderer does not provide desktop-style background blur here.
