# Pax — Todo implementation

## Feature
- Added a dedicated Todo route reachable from the main screen's Quick Access section.
- Added task creation, editing, deletion, completion checkboxes and Active / All / Completed filters. Completing a task disables its reminder.
- Tasks can be assigned to any existing Space; the global Todo list includes the Space emoji/name.
- Task data is stored in Room and survives process/device restarts.
- Task deadlines support a date and time. Each task can optionally enable a reminder.

## Notifications
- Added Android 13+ `POST_NOTIFICATIONS` permission request only when a user saves a task with reminders enabled.
- If permission is denied, the task is saved with reminders disabled and an explanation is shown.
- Reminders use `AlarmManager.setAndAllowWhileIdle()` so no exact-alarm special permission is needed. Android may defer delivery in Doze or battery-saving modes.
- Added notification channel `todo_reminders`.
- Added boot/package-replacement receiver to restore pending alarms.
- Notification taps deep-link into the Todo route on both cold and warm app starts.
- Reminder receiver checks the current Room row before posting, ignoring stale alarms after edit/completion/deletion.
- Disabling, completing or deleting a task cancels both its alarm and any already displayed notification; a new future deadline replaces the old reminder.
- Restoring overdue tasks after process start keeps an already displayed notification visible.

## Data and migrations
- Added `TodoTask` entity and `TodoDao`.
- Serialized task create/update/delete operations so rapid user actions cannot leave reminder scheduling out of sync with Room updates.
- Added migration `7 → 8` creating `todo_tasks` plus indices for `spaceId` and `isCompleted`.
- Updated `SpaceDao.deleteWithContent()` to delete Todo tasks inside the same transaction as notes, folders and spaces.
- Updated `NotesViewModel` to capture every task ID, commit the Space/content deletion transaction, then cancel alarms and notifications for all removed tasks (including completed ones).

## Previous functionality retained
- Custom Space emoji and migration `6 → 7`.
- Bulk Space deletion.
- Graph clipping, floating simulation and shorter node drag hold.
- Existing notes, folders, links and navigation.

## Files added
- `app/src/main/java/com/example/paxik/data/TodoTask.kt`
- `app/src/main/java/com/example/paxik/data/TodoDao.kt`
- `app/src/main/java/com/example/paxik/notifications/TodoReminderScheduler.kt`
- `app/src/main/java/com/example/paxik/notifications/TodoReminderReceivers.kt`
- `app/src/main/java/com/example/paxik/ui_config/notes/TodoViewModel.kt`
- `app/src/main/java/com/example/paxik/ui_config/notes/TodoScreen.kt`
- `app/src/test/java/com/example/paxik/data/TodoTaskTest.kt`

## Files modified
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/example/paxik/MainActivity.kt`
- `app/src/main/java/com/example/paxik/data/AppDatabase.kt`
- `app/src/main/java/com/example/paxik/data/SpaceDao.kt`
- `app/src/main/java/com/example/paxik/ui_config/notes/NotesRoute.kt`
- `app/src/main/java/com/example/paxik/ui_config/notes/NotesScreen.kt`
- `app/src/main/java/com/example/paxik/ui_config/notes/NotesViewModel.kt`
- `Pax_Context.md`


## Launcher branding update

- Replaced the default Android Studio launcher graphic with the supplied Pax connected-node logo.
- Added a transparent high-resolution logo master under `app/src/main/assets/branding/`.
- Added an adaptive-icon foreground and a solid black background.
- Updated all legacy density buckets and round launcher icon assets.
- Added a monochrome adaptive icon layer for themed icons on supported Android versions.
- Kept the manifest launcher resource references unchanged.
