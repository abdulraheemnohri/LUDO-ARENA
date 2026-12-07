# Phase 1 implementation notes

Phase 1 includes the Android app foundation, Compose navigation, Material 3 theme, Room player profile storage, game library placeholders, settings UI, pure Kotlin Ludo rules and a Pass & Play gameplay screen.

## Rule model
Each token uses progress -1 for yard, 0..51 for the shared track, 52..57 for the home lane, and 57 as the finished position. The engine maps relative progress to each player's global start offset to resolve captures.

## Scope boundaries
Bluetooth, Wi-Fi Direct, LAN, 3D rendering, 16-player Mega Ludo, tournaments and the remaining game library are later milestones and require dedicated implementation and device testing.
