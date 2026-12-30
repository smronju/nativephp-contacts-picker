# Changelog

All notable changes to this project will be documented in this file.

## [1.1.1] - 2026-12-30

### Fixed

- Android: picking a contact crashed the app with a `SecurityException` on devices that refuse the separate phone number lookup without `READ_CONTACTS`. The picker now asks for a phone number directly, which returns the name and number in one row and still needs no permission.

### Changed

- Android: the picker lists only contacts that have a phone number, one entry per number, so the user chooses which number to use.

## [1.1.0] - 2026-08-20

### Added

- `ContactPicked` now also carries `?string $phone` — the picked contact's first phone number on file, or `null` when they have none. `$name` and its behavior are unchanged.

## [1.0.0] - 2026-08-15

### Added

- `ContactsPicker::pick()` presents the system contact picker (iOS `CNContactPickerViewController`, Android the system contacts picker via `ACTION_PICK`) and reports the chosen contact's name via the `ContactPicked` event.
- No contacts permission required on either platform — both pickers are system-mediated.
