<p align="center"><img src="docs/icon-512.png" width="128" alt=""></p>

<h1 align="center">Marginalia</h1>

<p align="center">A step counter in the style of medieval manuscripts: your steps lead a runaway out of hell.<br>
<a href="https://bigdevwhale.github.io/stillcraft/apps/marginalia/">Website</a> · <a href="https://github.com/bigdevwhale/marginalia/releases/latest/download/Marginalia.apk">Download APK</a> · <a href="README.ru.md">Русский</a></p>

Hell pays a branch a day. Forever. Everyone who runs from here runs up, to the gates, and they all get caught. Our runaway – a man or a woman, you choose – learns that the real way out is at the very bottom, and runs down: through the nine circles of hell, past Lucifer, up the mountain of Purgatory and on into Paradise. Every step you take is the runaway's step. The whole road is about 2.7 million steps – roughly half a year at 15,000 a day.

<p align="center">
<img src="docs/screenshots/en/1-path.png" width="200" alt="The road">
<img src="docs/screenshots/en/3-read.png" width="200" alt="A page of the story">
<img src="docs/screenshots/en/4-satchel.png" width="200" alt="The satchel">
<img src="docs/screenshots/en/5-margins.png" width="200" alt="Drolleries">
</p>

## What's inside

- **A daily lesson.** Do the lesson to earn a branch; walk twice as far for a branch with a leaf. The lesson follows you: nine tenths of what you usually walked the week before.
- **Guardians.** At the way out of every circle stands a guardian with a trial: one day of twice the usual, three lessons in a row, a walk before seven in the morning or after nine at night. Hell's guardians take bribes in branches. Purgatory's don't.
- **The road book.** 189 pages of the story open as you walk, with a miniature for every circle. Guardians read out other people's muddled sins from your case file; at the start you choose what you were really sent down for, and that line is read aloud at the very end.
- **Margins.** 60 drolleries – the odd beasts of medieval manuscript margins. Some wait in the margins of chapters, others come for special walks: an early start, a lesson at full moon, Friday the 13th.
- **The satchel.** Branches, your run of lessons and indulgences: an indulgence forgives a missed day so the run goes on. And a «Wanted» poster whose portrait grows more like you with every circle. In Purgatory seven P's are cut on your forehead, and each terrace wipes one away.
- **Postcards.** The day, the «Wanted» poster, a charter for a guardian passed and the margins with drolleries – as a picture to share.
- **Steps.** The phone's step counter counts, even with the app closed. Watches and bands connect through Health Connect.
- A runaway man or woman, English and Russian. No account, no ads, no internet; everything stays on the phone, and the whole road can be saved to a file.

<p align="center">
<img src="docs/screenshots/en/2-book.png" width="200" alt="The road book">
<img src="docs/screenshots/en/6-map.png" width="200" alt="The map">
<img src="docs/screenshots/en/7-postcard.png" width="200" alt="A postcard">
<img src="docs/screenshots/en/8-she.png" width="200" alt="The runaway woman">
</p>

## Install

1. Download [Marginalia.apk](https://github.com/bigdevwhale/marginalia/releases/latest/download/Marginalia.apk) to your phone.
2. Open it and allow installs from this source when Android asks.
3. Choose who runs and go for a walk.

Needs Android 9 or newer.

## Build

```
./gradlew assembleDebug              # app.marginalia.dev
./gradlew assembleDebug -Pdemo       # app.marginalia.demo with 70 days already walked
```

All the miniatures were drawn with Codex (tools/gen_art.py) and cut from sheets by tools/cut.py.

Part of [StillCraft](https://bigdevwhale.github.io/stillcraft/) – small free apps with no ads. MIT licence.
