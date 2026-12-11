# BetterDifficulty

Projekt moda na `Minecraft 1.21.1` inspirowany Majrusz, rozwijany bez kopiowania kodu 1:1.

## Aktywne loadery
- NeoForge
- Fabric

## Struktura
- `common` - wspolna logika, modele, serwisy i config
- `neoforge` - adapter runtime NeoForge
- `fabric` - adapter runtime Fabric

## Build
```powershell
./gradlew :common:build :neoforge:build :fabric:build
```

## Config
- Plik glownej konfiguracji: `config/betterdifficulty/difficulty.json`
- Reload bez restartu: `/betterdifficulty config reload`

## Zakres gameplay
- Difficulty (GameStage, Blood Moon, scaling)
- Treasure Bags (dropy, progres per-player, sync klient-serwer)

## Poza zakresem
- UndeadArmy
- nowe custom moby/encje z oryginalu
- custom bloki/worldgen z oryginalu
