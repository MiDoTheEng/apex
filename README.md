# Apex

Top-down Formula 1 style racing for Android. Sister game to Stripe.

- 6 circuits with real layouts (straights, hairpins, chicanes): Marina (twilight), Pinewood (forest), Dunes (desert), Riviera (coast at sunset), Harbour (street), Midnight (floodlit night street).
- 12-car grid of fictional teams, five red start lights, laps, timing tower, minimap, fastest lap.
- DRS in the DRS zones when within 1 s of the car ahead, BOOST battery that recharges under braking.
- Assists: braking assist, racing line (green / yellow / red), automatic DRS.
- Season mode with F1 points, quick race with podium unlocks, garage livery editor (team, colours, helmet, number, name).
- Steering: drag, on-screen buttons or tilt. Game controllers supported.
- Battery: the game loop and audio stop whenever you are not racing; Battery saver mode runs at 30 fps.

The game is `app/src/main/assets/index.html` inside a WebView wrapper. Every push to `main` builds `Apex.apk` and attaches it to the **latest** release.
