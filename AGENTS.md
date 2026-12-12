# AGENTS.md

## Repository scope

This repository contains a Minecraft Fabric mod. Preserve the existing public API, artifact name, mod ID, package layout, and compatibility constraints unless a maintainer explicitly requests a breaking change.

## Environment and build

- Use the Java version declared in `gradle.properties` and Gradle configuration.
- On the command line, run repository tasks through the Gradle Wrapper.
- Common validation: `./gradlew clean build` on Unix-like systems or `gradlew.bat clean build` on Windows.
- Do not hard-code a developer-specific JDK path, workspace path, username, or local Minecraft instance.
- Do not commit generated build output, IDE state, Gradle caches, run directories, logs, or local configuration.
- Keep dependency versions in Gradle properties or the version catalog rather than duplicating them across source files.

## Minecraft and mappings

- Follow the Minecraft and Fabric versions declared by the project.
- Do not mix Yarn, Mojang intermediary, or official mapping assumptions in the same source change.
- If the project uses official Mojang names, keep official names for classes and methods.
- Do not enable remapping tasks or change mapping behavior unless the mapping strategy is intentionally revised.
- Check `fabric.mod.json` for entrypoints, mixins, dependencies, environments, and suggested integrations after dependency or entrypoint changes.

## Source conventions

- Make surgical changes and preserve existing behavior outside the requested scope.
- Add comments only for non-obvious compatibility, geometry, synchronization, or indexing logic.
- Keep server and client responsibilities separated.
- Do not introduce a server dependency on client-only libraries.
- Optional integrations must be guarded or declared as optional dependencies.
- Do not add migration or compatibility code for a removed project name, old mod ID, or old namespace without an explicit requirement.

## Configuration

- Keep one canonical config file and expose it through the existing public config API.
- Config GUI fields must read and write the same values used at runtime.
- Save config changes through the existing save path.
- Reload changed config values without introducing duplicate state.
- Do not store secrets or machine-specific values in committed config.

## Networking

- Register and use only the documented custom-payload channels required by the project.
- Keep payload codecs small and type-safe.
- Use entity network IDs for entity packets; do not substitute UUIDs.
- Preserve pending-state handling for payloads received before the corresponding entity is present on the client.
- Document plugin-server integration using generic packet APIs rather than tying the project to one server implementation.

## Collision and entity geometry

- Distinguish display types and entity types before adding or filtering collisions.
- Avoid using a full axis-aligned bounding cuboid for transformed displays when a decomposed shape is available.
- Account for rotation, translation, scale, mirrored scale, and the entity position.
- Cache expensive shape computation and invalidate it when relevant state changes.
- Use spatial or broad-phase filtering when it reduces candidate checks.
- Keep degradation/fallback limits bounded to avoid excessive allocations or collision-volume growth.

## Tests and validation

- Run the smallest relevant Gradle validation task first, then the full build when the change affects packaging or metadata.
- Run `git diff --check`.
- For networking, mapping, mixin, or packaging changes, verify classes and resources in the built JAR.
- For runtime-only bugs, state what could not be reproduced locally instead of claiming a fix from compilation alone.

## Public repository hygiene

- No credentials, private URLs, personal paths, or machine-specific metadata.
- Keep README examples generic and reproducible.
- Keep third-party attribution only when legally or functionally required.
- Preserve licenses and avoid copyright-sensitive copied implementation details.
