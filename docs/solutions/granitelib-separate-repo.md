# GraniteLib lives in its own repository

## Change

GraniteLib is no longer a Gradle subproject of Granite Skills.

- Library source: https://github.com/Discount152/Granite-Library
- Local sibling checkout used here: `F:\FabricAuraSkills\Granite-Library`
- Granite Skills still depends on the separate `granitelib` Fabric mod at runtime (`fabric.mod.json` floor `>=0.2.0-alpha.23`).
- Skills-owned integration stays in this repo: `FabricGraniteLibMenuBridge` and the menu GUIs.

## Compile against the packaged jar

`:fabric` resolves `granitelib-fabric-<granitelibVersion>.jar` from, in order:

1. `-PgranitelibJar=<path>` or `GRANITELIB_JAR`
2. `libs/`
3. `.granitelib/` (CI checkout)
4. sibling `../Granite-Library/granitelib-fabric/build/libs/`

The library jar is not nested into `GraniteSkills-*.jar`.

## Verify

- Granite-Library: `./gradlew build` produces `granitelib-fabric/build/libs/granitelib-fabric-0.2.0-alpha.23.jar` and runs library + independent consumer tests.
- Granite Skills: `./gradlew -PfabricOnly=true :fabric:clean :fabric:build` after the library jar exists.
- Dedicated servers still need both jars in `mods/`.
