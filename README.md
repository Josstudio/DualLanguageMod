# Dual Language

Mod cliente para Minecraft Java 26.1.x con Fabric. Carga un idioma secundario al mismo tiempo que el idioma normal del juego y permite mostrarlo inmediatamente con una tecla.

## Uso

- Mod loader: Fabric
- Minecraft: 26.1.x
- Java: 25 o superior
- Tecla por defecto: `K`
- Idioma secundario por defecto: `es_es`
- Config opcional mediante Mod Menu
- Modo de activación: `toggle` o `timer`
- Timer máximo: 300 segundos

El idioma secundario se toma de todos los resource packs activos, incluyendo vanilla y otros mods. Cuando presionas la tecla, el mod cambia la instancia global de `Language` a una capa secundaria; si una clave no existe en el idioma secundario, usa el idioma principal como respaldo.

## Cambiar idioma o tecla

- Idioma secundario: usa Mod Menu o edita `.minecraft/config/dual_language.properties`.
- Modo de activación y timer: usa Mod Menu o edita `.minecraft/config/dual_language.properties`.
- Tecla por defecto: cambia `GLFW.GLFW_KEY_K` en el mismo archivo.

## Compilar

Con Gradle instalado:

```powershell
gradle build
```

El `.jar` se genera en `build/libs/`.
