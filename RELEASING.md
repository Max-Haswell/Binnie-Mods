# Релизы

Релизы этого форка оформляются в стиле [Max-Haswell/Biomes-O-Plenty](https://github.com/Max-Haswell/Biomes-O-Plenty/releases):

- название релиза — `Binnie's Mods - vN`;
- ассеты — `Binnie.Mods-vN.jar` (+ `-dev` и `-sources` для разработки);
- тело — таблица «Внесённые изменения» (номер, описание, ссылка на коммит), раздел «Установка» и ссылка «Полный список коммитов» на сравнение с предыдущим тегом (у первого релиза форка её нет).

## Как выпустить следующий релиз

1. Напишите таблицу изменений в `release-notes/vN.md` (только саму таблицу, по одной строке на логическое изменение). Если файла нет, таблица соберётся автоматически из коммитов между тегами — вручную сгруппированные строки читаются лучше.
2. Соберите тело релиза и закоммитьте его как `.changelogs/vN.md` — именно этот файл GTNH release workflow публикует как описание:

   ```bash
   python3 tools/release_notes.py vN > .changelogs/vN.md
   ```

   Генератору нужны теги в локальном клоне (`git fetch --tags`), иначе не появится ссылка на полный список коммитов.
3. Поднимите внутреннюю версию в `build.gradle` (`version` и `ext.modVersion` = `N.0.0`) — она зашивается в jar (`mcmod.info`, `@Mod`) независимо от тега, потому что `gtnh.modules.gitVersion` отключён в `gradle.properties`. Закоммитьте `release-notes/vN.md`, `.changelogs/vN.md` и `build.gradle`, смержьте изменения в `master`.
4. Поставьте тег на `master` и запушьте его:

   ```bash
   git tag -a vN -m "Binnie's Mods vN" && git push origin vN
   ```

   Сработает workflow `Release tagged build`: соберёт мод, опубликует релиз из `.changelogs/vN.md`, а job `retitle-release` даст ему название `Binnie's Mods - vN` и переименует ассеты в `Binnie.Mods-vN.jar`.
