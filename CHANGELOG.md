# Changelog

<!--
Telegram: end each version's section with a hidden block for the StillCraft chat. Start it with a
line "<!-- tg", then 2-4 short lines in Russian for users (what is new, what is fixed), no markdown,
then close it like any HTML comment. The release notes carry it, and the chat bot posts those lines.
-->

## [1.2.2] - 2026-12-28

### Fixed
- **The road could be lost and the game begin anew (#9).** A phone that died in the middle of a save could leave both the road and its copy empty. Now a new record takes the old one's place only once it is whole on the disk, and besides the fresh copy there is one for each of the last three days the game ran.
- A damaged file no longer gets written over the good copy.
- «Restore» took any JSON file for a road and emptied the game. Now it takes only a saved road.

### Added
- «Walk on from a saved file» on the very first screen. If no copy of the road can be read, the game says so, and the damaged file is put aside, not erased.

<!-- tg
Путь теперь не пропадёт, даже если телефон выключится посреди записи: игра хранит свежую копию и ещё по одной за последние три дня
Продолжить с сохранённого файла можно прямо с первого экрана
«Восстановить» больше не принимает чужие файлы
-->

## [1.2.1] - 2026-12-18

### Fixed
- **An indulgence kept in reserve vanished (#6).** It was spent on any missed day of the past week, even an old one with another gap after it, which saved no run at all. Now it forgives a miss only when the day before it counts and forgiving it joins the run that goes on today; one bought for later waits for the next real miss.

### Added
- **When the portrait gets better (#6).** Under the wanted poster: «The portrait gets better after circle 3» (then 6 and 9).

<!-- tg
Индульгенция про запас больше не пропадает: она прощает только пропуск, который спасает текущую серию
Под портретом в розыске видно, после какого круга он станет похожее
-->

## [1.2.0] - 2026-12-08

### Added
- **The daily lesson by hand (#5).** Settings → Steps → «The daily lesson»: Auto (follows the week before, as it was), or 5,000, 8,000, 12,000, 15,000 steps. It applies from today, except that a lesson already done today is never taken back by a bigger one.
- **A note when a drollery turns up** for a special walk, «In the margins: …»; a tap opens it (#4).

### Fixed
- The rooster for 2,000 steps before six was given on a day the person slept (#4). A watch's long record or a long gap between the counter's readings was spread evenly over the hours, the small hours too; now a gap longer than two hours puts nothing before six.

<!-- tg
В настройках можно задать урок на день вручную: 5, 8, 12 или 15 тысяч шагов – или оставить «Сам», как было.
Петух с трубой больше не достаётся тем, кто в шесть утра спал: длинные записи браслета не размазываются на ночные часы.
О найденной дролери теперь приходит уведомление.
-->

## [1.1.0] - 2026-12-04

### Added
- **A widget for the home screen (#1, #3).** «Steps today»: a leaf of parchment with the miniature of where the runaway is, today's steps of the day's lesson, an ink line that turns gold once the lesson is done, and how far it is to the next guardian. It is 4×2 by default and can be resized; a low one keeps the number and the line. It follows the steps as they come; a tap opens the book.

<!-- tg
Появился виджет «Шаги за сегодня» для рабочего стола: пергамент с миниатюрой места, шаги из урока дня и путь до стража
Размер можно менять – в низком виджете остаются число и полоса
-->

## [1.0.1] - 2026-12-03

### Changed
- The Russian text of the whole app was edited for natural wording: all 189 pages of the story, the guardians, the sins, the hints, the settings, the postcards and the chronicle. A missing she/he mark in Purgatory was fixed.

<!-- tg skip -->

## [1.0.0] - 2026-12-03

First release.

- Your steps lead a runaway out of hell – down through the nine circles, past Lucifer, up the mountain of Purgatory and into Paradise. About 2.7 million steps, half a year at 15,000 a day. The runaway is a man or a woman, your choice.
- A daily lesson that follows how you walk pays a branch; twice the lesson pays a branch with a leaf.
- 31 guardians with trials (a long day, a run of days, a walk at dawn or late in the evening, a full week); hell's guardians take bribes, Purgatory's don't.
- 189 pages of the story with manuscript miniatures; at the start you choose what you were sent down for, and that line is read out at the very end.
- 60 drolleries in the margins, indulgences that forgive a missed day, a «Wanted» poster that grows more accurate, seven P's in Purgatory, a chronicle.
- Postcards to share: the day, the poster, a charter for a guardian passed, the margins.
- The phone's step counter, in the background too; watches and bands through Health Connect. Backup to a file, no internet. All art drawn with Codex. English and Russian.

<!-- tg
Новое приложение – «Хождение по мукам». Шагомер в духе средневековых рукописей: твои шаги выводят беглеца из ада вниз, через Чистилище в рай.
За выполненный урок платят веткой. Стражей на выходе из кругов проходят испытанием или подкупают ветками.
По дороге открываются 189 страниц истории с миниатюрами и 60 дролери на полях. Весь путь – около полугода при 15 000 шагов в день.
-->
