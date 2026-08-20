# Changelog

All notable changes to this project will be documented in this file.

## [1.1.0] - 2026-08-20

### Added

- `ContactPicked` now also carries `?string $phone` — the picked contact's first phone number on file, or `null` when they have none. `$name` and its behavior are unchanged.

## [1.0.0] - 2026-08-15

### Added

- `ContactsPicker::pick()` presents the system contact picker (iOS `CNContactPickerViewController`, Android the system contacts picker via `ACTION_PICK`) and reports the chosen contact's name via the `ContactPicked` event.
- No contacts permission required on either platform — both pickers are system-mediated.
