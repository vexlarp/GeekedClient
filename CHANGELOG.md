# Changelog

## 1.20.1 (25 December 2026)

- The download is much smaller: about 4 MB instead of 13 MB. The katana, karambit and butterfly knife skins are compressed, with the same designs.
- The weapon skins now use about a quarter of the graphics memory.

## 1.20.0 (25 December 2026)

This covers everything since 1.16.0, the last public release.

### New weapon models

- The karambit, butterfly knife and katana were rebuilt in Blender with much more detail, and the katana is bigger in the hand.
- Each weapon has its own look for the wooden, stone, copper, iron, gold, diamond and netherite sword.
- The karambit and butterfly knife have original rare patterns: blue crystal with flecks of gold on diamond, glowing embers on netherite, a sunset fade on gold, teal swirls on copper and folded, heat-tinted steel on iron.

### Better animations

- New inspect animations for all three weapons. Thrown blades fall with real gravity, the karambit swings on its ring like a pendulum, and the butterfly knife's handles bounce off their stops.
- New hit animations. Quick clicks flow into a combo, and the blade drags for a moment when it hits something.
- Weapons lag behind slightly when you turn, and dip when you land.
- Inspect sounds now line up with the movement.

### Performance

- Weapons, wings and motion blur are now drawn by the graphics card. On our test PC at 1600×900 with every effect on, first person went from about 550 to 717 FPS and third person from about 318 to 560 FPS, compared with the build before this work.
- The FPS counter now counts every frame the game really draws, so it stays correct when your frame rate is capped or the HUD was hidden.

### Copyright cleanup

- The Spotify logo in the menu is now a plain music note.
- As in 1.16.0, the download has no copyrighted recordings. Griddy, Laugh It Up and Take the L still play their animations, without music.
