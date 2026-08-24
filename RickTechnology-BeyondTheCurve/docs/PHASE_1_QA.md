# Phase 1 QA

> Status: `[historical QA]`. This preserves the first border-interaction acceptance pass; current release results belong in the unified test panel.

1. Launch client with both mods and verify both appear in the Mods list.
2. In a world with a small border, confirm a normal player cannot place, use or break blocks outside it.
3. Travel outside through an Evil Morty yellow portal. Confirm block placement, block use and block breaking now work.
4. Confirm spawn-protected blocks still cannot be modified by a non-operator even with a valid yellow pass.
5. Confirm the vanilla red border vignette is absent and the translucent “当前处于边界之外” HUD is shown.
6. Return inside the border and confirm the custom HUD disappears.
7. Disable `evilMortyBypassesWorldBorder` in the parent server config and confirm outside interaction is denied.
8. Launch a dedicated server with both mods and repeat steps 2–7 from a client carrying both mods.
