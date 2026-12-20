# Damage holograms on Fabric (scope basis)

## Approved reference behavior (Bukkit / wiki)

- `wiki/main-config/index.md` — Damage holograms require **HolographicDisplays or DecentHolograms** (and related hooks) with `damage_holograms.enabled`.
- `wiki/compatible-plugins.md` — Damage indicator holograms are provided through those plugins, not vanilla entities.
- Bukkit implementation: `bukkit/.../hooks/HologramsHook.java`, `DecentHologramsHook.java`, `FancyHologramsHook.java`, wired from `Hooks` and `plugin.yml` soft-dependencies.

## Fabric port status (2.3.247)

- **Config keys** ship in `common/src/main/resources/config.yml` and `Option.DAMAGE_HOLOGRAMS_*` (parity with Paper config surface).
- **No Fabric runtime** creates holograms: there is no entity renderer or protocol hook equivalent to the Bukkit hologram plugins. `fabric/` contains no damage-hologram listener.
- This is **not** listed in the seven `AC-EXCL-*` third-party cases (Jobs, Economy, WorldGuard, Vault, PAPI, Mythic, ProtocolLib). It is **deferred Fabric parity**, same class as optional hologram *plugin integration* in `fabric/PARITY_BACKLOG.md` (line 16: hologram plugins not integrated).

## How completion treats it

- Do **not** mark damage holograms PASS on Fabric without a hook implementation.
- Do **not** add an undocumented `AC-EXCL-*` row without basis; record evidence as **not ported** with refs above.
- Re-enabling on Fabric would require a new hook target (vanilla text display entities, a named Fabric hologram mod, or a small built-in display), out of scope for the 26.3 menu/stats completion track unless explicitly scheduled.