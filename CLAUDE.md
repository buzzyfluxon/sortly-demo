# Sortly: instructions for Claude

Sortly is an Android SMS/MMS app (Kotlin, Jetpack Compose, Material 3) that sorts every text into tabs, extracts OTPs, bills, trips and spending, and keeps scams out of the inbox. Everything runs on the device. The full product brief, with the reference screenshots, is in `docs/Sortly_Build_Brief.pdf`. Read it before starting any step.

The reference screenshots show the old name "Clearbox" and an indigo look. The app is named Sortly and uses the teal look below. Never use the name Clearbox.

## Working rules

1. Work one step at a time, in the order under "Build order". Do not start a step until the previous one builds and its tests pass.
2. The project is built only by GitHub Actions (`.github/workflows/build.yml`). The owner does not use Android Studio. If a local Android SDK and Gradle exist, run `gradle testDebugUnitTest assembleDebug` first. Either way, push to `main`, wait for the Build Sortly run, read its log, and fix every error and warning you caused until the run is green. Never report a step as done while the run is red or unchecked.
3. Write no comments. No KDoc, no `//` notes, no TODO markers. Use clear names instead. The only exception is a short comment explaining a non-obvious Android platform rule that would otherwise look like a bug.
4. Keep files small and focused. One screen or one class per file. Prefer plain Kotlin and the libraries already in `app/build.gradle.kts`. Ask before adding a dependency.
5. Do not add permissions beyond the list below. Do not add location, microphone, call log, accessibility or storage permissions.
6. Never send message content, sender names or derived data off the device. No analytics or crash reporting that includes message text. Network is used only for MMS and the user's own Google Drive backup.
7. Keep every user-facing string in `res/values/strings.xml` once the screens are stable. Amounts use the rupee sign.
8. Write unit tests for all pure logic (parsers, classifiers, date handling). UI is not unit tested.
9. Database access, SMS provider access and parsing never run on the main thread.
10. When something in the brief is unclear, make the simplest choice that matches the screenshots and state the choice in one line. Do not stop to ask unless the choice changes the product.
11. Every feature is free. No PRO tier, badge, paywall, billing or upgrade prompt anywhere, even where the brief says PRO.

## Project layout

```
app/src/main/java/com/sortly/app/
  MainActivity.kt          entry point, setup gate, navigation state
  ComposeSmsActivity.kt    handles sms:/smsto: links
  Notifier.kt              message notifications
  core/                    pure Kotlin logic (OtpExtractor, Classifier, BillParser, DeliveryParser, TripParser, ReminderRules)
  data/                    SMS provider access, contacts, Room database, ItemIndexer
  reminders/               WorkManager scheduler and worker for reminder notifications
  receivers/               SmsReceiver, MmsReceiver, HeadlessSmsSendService
  ui/                      Compose screens
  ui/theme/                Color.kt, Type.kt, Theme.kt
app/src/test/java/com/sortly/app/core/   unit tests
docs/Sortly_Build_Brief.pdf
```

Package is `com.sortly.app`. minSdk 26, targetSdk and compileSdk 35.

## Design system

- Primary teal `#0F766E`, light teal `#2DD4BF`, accent amber `#F59E0B`, mint `#E6F4F1`, page background `#F2FAF8`, ink `#14211F`, muted `#5B6B68`.
- Category colors: travel pink `#FCE4F1`, money green `#D9F5E5`, bills amber `#FDE9B8`, safety red `#FDD8D4`.
- Light and dark themes through `SortlyTheme`. Only use `MaterialTheme.colorScheme` and `MaterialTheme.typography` in screens, never hard-coded colors.
- Rounded cards (24dp), pill chips, big bold headings, OTP codes in `displayLarge`. Soft elevation only. No glow, no gradients on cards.
- Font is Plus Jakarta Sans. When the font files are added to `res/font`, update `Type.kt` only.
- App icon: teal background, white speech bubble made of three lines, one amber line. The icon file will be supplied. Until then keep the default launcher icon.

## Permissions (allowed list)

READ_SMS, RECEIVE_SMS, SEND_SMS, RECEIVE_MMS, RECEIVE_WAP_PUSH, READ_CONTACTS, POST_NOTIFICATIONS, READ_PHONE_STATE, READ_PHONE_NUMBERS, RECEIVE_BOOT_COMPLETED, SCHEDULE_EXACT_ALARM, INTERNET, ACCESS_NETWORK_STATE, CHANGE_NETWORK_STATE, VIBRATE, WAKE_LOCK. Optional and requested only on use: USE_BIOMETRIC, FOREGROUND_SERVICE with data sync type.

Use system pickers instead of permissions: the folder picker for backup, the photo picker for MMS photos, the camera and calendar insert intents for those actions. Reminders and scheduled messages fall back to approximate timing if exact alarms are denied.

## Releases

- Every push to `main` builds and tests the app and uploads the APK as a run artifact.
- To publish a release, commit everything, then push a tag: `git tag v0.1.0 && git push origin v0.1.0`. The workflow builds `Sortly-0.1.0.apk` and attaches it to a GitHub Release with generated notes.
- Releases are debug-type APKs signed with the committed `app/debug.keystore`, so every build has the same signature and installs over the previous one. Keep that file. Do not rename the keystore, alias or passwords.
- Before tagging a release, the owner's checklist is: green run, version tag higher than the last, and a one-line note of what changed.
- Install on a phone: open the release page, download the APK, allow installs from the browser when asked, then open it.
- Use `gradle`, not `./gradlew`, because the wrapper jar is not committed.

## Build order and status

1. Done: project setup, theme, manifest permissions, `OtpExtractor` with tests.
2. Done: default SMS app (role request, receive, store, send, conversation list, chat screen, notifications).
3. Done: inbox tabs and automatic sorting (`Classifier`, category chips with unread counts, search, Unread filter, Mark all read, long-press to move a conversation).
4. Done: OTP notification (large code, Copy code and Mark read actions, private on the lock screen, 10 minute timeout) and the `TodayStrip` component, which stays hidden until step 5 supplies items.
5. Written, awaiting a green Build Sortly run: reminders (bills, recharge, deliveries, trains, flights), trip cards, Room, WorkManager notifications. Mark Done only after the run is green and it has been tried on a phone.
6. Written, awaiting a green Build Sortly run: scam detection (`ScamDetector`, scoring rules in `core/`), `Category.SPAM` from `Classifier`, hidden Spam folder (`SpamScreen`, opened from the "Spam N" button that appears only when spam exists), Report spam in the long-press menu, Not spam in the folder. Spam never notifies and never creates reminders. Saved contacts are never spam. OTP messages are never spam.
7. Backup to a chosen folder and the Money screen. Google Drive backup is dropped for now and left for a future update. Written, awaiting a green run: folder backup and restore (`BackupCodec`, `BackupManager`, Backup tab, system folder and file pickers, no storage permission) and the Money tab (`TransactionParser`, `SpendSummary`, month totals, top merchants, recent list, no PRO label or paywall). Google Drive backup is out of scope: do not add Google sign-in or Drive libraries until the owner asks.
8. Permission education screens, MMS photos, dual SIM, scheduled messages, Play Console declaration notes.

### Step 5 detail: reminders and trip cards

- Add Room and WorkManager (`androidx.room:room-runtime`, `room-ktx`, `room-compiler` with KSP, `androidx.work:work-runtime-ktx`). Add the KSP plugin that matches the Kotlin version. Move category overrides into Room.
- Store parsed items: bills (biller, amount, due date), recharge expiry, deliveries (courier, item, expected date, stage), flights and trains (route, PNR, coach, seat, departure, status). Keep the source message id on each item.
- Pure parsers in `core/`, each with table-driven tests built from realistic Indian SMS: `BillParser`, `DeliveryParser`, `TripParser`. Dates and amounts must handle formats like `14-Dec-26`, `14/12/2026`, `Rs.1,240.00`, `INR 18,430`.
- Index existing messages once on first run, then each new message in `SmsReceiver`.
- Add bottom navigation: Messages and Reminders. Reminders screen follows the reference: title with "N today, M this week", chips All, Bills, Travel, Deliveries, cards with due badges such as "In 4 days", delivery progress line.
- Feed `TodayStrip` with items due within two days.
- Trip card screen: route, status, PNR, departure, coach and seat, Add to calendar (calendar insert intent), View SMS, and the updates timeline.
- A WorkManager job posts a reminder notification one day before and on the morning of each due date. Use exact alarms only if permitted, otherwise approximate timing.

## Deferred verification

The owner will build and test everything at the end, after the last step. Until then nothing below is confirmed, and steps 5 and 6 stay marked "written". Fix whatever the first run reports before any new work.

1. Push to `main`. Open the Build Sortly run. Paste any compile error, test failure or warning to Claude to fix. Expect the first run to surface errors from steps 5 and 6 together, because neither was compiled when written.
2. Unit tests to watch: `ScamDetectorTest`, `ClassifierTest` (new `scamMessages`, `otpBeatsScamRules`), and every step 5 parser test.
3. Phone checks for step 5: first-run indexing fills Reminders, "N today, M this week" is right, chips filter, due badges read "In 4 days", a train or flight SMS opens the trip card, Add to calendar opens the calendar, View SMS opens the thread, a reminder notification arrives the day before and the morning of the due date.
4a. Phone checks for step 7: Backup tab, Choose folder, pick a folder, Back up now, and a `Sortly-backup-*.sortly` file appears there. Restore on the same phone adds 0 new messages. Restore on a phone with fewer texts adds the missing ones, category moves come back, and Reminders refill. Money tab: this month's Spent and Received match your bank texts, Previous and Next change the month, merchants look sensible. Report any bank text that shows the wrong merchant or amount so `TransactionParser` can be fixed.
4. Phone checks for step 6: send the phone a scam-style text from another number (fake KYC link, lottery, part-time job). It must not notify and must appear under Spam. A real bank debit alert and a real OTP must stay in their tabs and notify. Long-press a conversation, Report spam, and it moves to Spam. Open Spam, tap Not spam, and it returns to a tab. A saved contact sending a link is never spam. The Spam button disappears when the folder is empty.
5. Tune `ScamDetector` from real misses: false positives are fixed with Not spam and by adding the sender's domain to `trustedDomains`.

## Definition of done for every step

- The GitHub Actions run on `main` is green (tests and `assembleDebug`) with no new warnings.
- Screens match the reference layout, with the Sortly colors and name.
- No comments, no unused code, no unused imports, no new permissions.
- A short summary of what changed and how to test it on a real phone. Emulators cannot receive real SMS.

## Known gaps

- MMS receive and send are stubs (`MmsReceiver`).
- Conversation list still reads the system provider directly. Room holds reminders, trip updates and category overrides.
- Reminder notifications use WorkManager timing (about 9 AM, approximate). Exact alarms are not used yet.
- Reminder and trip icons are Unicode glyphs until an icon set is approved.
- No dual SIM selection yet.
- Backup holds texts and category moves only, not MMS, and is manual. Restored texts need Sortly to be the default SMS app.
- Money reads only bank and card texts that Sortly classes as Transactions.
- Spam rules are keyword and link scoring with threshold 3, tuned on sample texts only.
- Font is the system default until Plus Jakarta Sans files are added.
