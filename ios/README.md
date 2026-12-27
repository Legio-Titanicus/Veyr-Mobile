# Veyr для iOS

Порт Android-приложения на Swift и SwiftUI. Минимальная версия iOS 15.0.

## Сборка

Нужен macOS с Xcode и [XcodeGen](https://github.com/yonaskolb/XcodeGen).

```sh
./ios/build-ipa.sh   # ios/build/Veyr.ipa
```

Без Mac: GitHub Actions, workflow `iOS`, артефакт `Veyr-ipa`.
Тег `ios-v*` публикует `.ipa` в GitHub Releases.

## Установка

Откройте `Veyr.ipa` в TrollStore. Если TrollStore недоступен, тот же файл
устанавливается через SideStore с бесплатным Apple ID (подпись живёт 7 дней).
