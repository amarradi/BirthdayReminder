# Birthday Reminder

**English** | [Deutsch](README.de.md)

### 📱 More apps by Marcus Radisch / Weitere Apps von Marcus Radisch

➡️ [More apps by Marcus Radisch on Google Play](https://play.google.com/store/search?q=pub%3AMarcus%20Radisch&c=apps)  
➡️ [Weitere Apps von Marcus Radisch bei Google Play](https://play.google.com/store/search?q=pub%3AMarcus%20Radisch&c=apps)

Birthday Reminder is an Android app that reminds you of upcoming birthdays
from your address book, so you never miss one again.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Birthday list with today's birthday at the top">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Congratulate via call or another app, with the right number for each">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Editing a contact's birthday">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Notifications for a birthday today and for the upcoming birthdays">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Compact settings for reminders and colors">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="200" alt="About page with project idea, thanks and testimony of faith">
</p>

In dark mode:

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="200" alt="Birthday list in dark mode">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="200" alt="Congratulate sheet in dark mode">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/9.png" width="200" alt="Editing a contact's birthday in dark mode">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/10.png" width="200" alt="Notifications in dark mode">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/11.png" width="200" alt="Settings in dark mode, with the theme set to Dark">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/12.png" width="200" alt="About page in dark mode">
</p>

## Features

- **All birthdays at a glance:** every contact with a birthday, sorted by the
  next birthday and grouped by month, with the contact photo (or initials) and
  the age they are turning.
- **Today first:** today's birthdays get their own card at the top with a
  *Congratulate* button.
- **Congratulate in one tap:** call, write on WhatsApp, Signal or Threema
  (only those the contact uses) or share with any other app, with a prepared
  message like
  *"Happy birthday, Emma! 🎂"*.
- **Missed a birthday?** The *Recent birthdays* button in the toolbar shows
  the birthdays of the last 3, 7, 14 or 30 days (your choice is remembered),
  so you can still send a belated congratulation like
  *"Happy belated birthday, Emma! 🎂"*.
- **Daily reminders:** every person with a birthday today gets a
  notification of their own, with buttons to congratulate right away. A
  second notification lists the birthdays of the next days, one line per day
  with the names separated by commas. Each has its own switch and time, e.g.
  birthdays in the morning and the upcoming ones in the evening. A reminder
  missed while the phone was asleep is shown when you open the app.
- **Round birthdays highlighted:** 18th, 30th, 40th, … are marked in the list
  and in the notification.
- **Edit birthdays:** add, change or delete birthdays (also without a year)
  directly in your address book, for every account of a contact.
- **Open messengers:** tap a messenger account (WhatsApp, Signal, Threema,
  Telegram, …) to open the chat; long tap for voice and video calls.
- **Search** for contacts by name, ignoring case and accents.
- **Contacts without birthday** have a filter of their own above the list,
  so you can look at them on purpose and add the missing birthdays.
- **Material 3 design** with light and dark theme, and optionally the system
  colors (Material You) on Android 12 and newer.
- English and German.

## Privacy

Birthday Reminder respects your privacy: it reads and writes only your local
address book and does not send any data anywhere. It needs no internet
permission.

See the [privacy policy](PRIVACY.md).

## Requirements and building

The app runs on Android 6.0 (API 23) and newer.

To build it yourself, you need JDK 17:

```sh
./gradlew assembleDebug
```

The APK is then in `app/build/outputs/apk/debug/`.

## Contributing

Bug reports, translations and pull requests are very welcome!

This app is provided "as is", without any express or implied warranty.

## Thanks to sealor

Birthday Reminder was created by **Stefan Richter
([sealor](https://github.com/sealor))**, who developed and maintained it for
many years. He kindly allowed me to continue his app. Thank you, Stefan!

All fame and honor go to sealor.

## License

[MIT License](LICENSE), Copyright (c) 2017 Stefan Richter,
Copyright (c) 2023-2026 Marcus Radisch

The licenses of the app and of all libraries it uses (Apache License 2.0)
can also be viewed in the app under
*Settings › About › Open source licenses*.
