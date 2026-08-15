# NativePHP Contacts Picker

Presents the system contact picker (iOS: `CNContactPickerViewController`, Android: the
system contacts picker via `ACTION_PICK`) for [NativePHP Mobile](https://nativephp.com)
and returns the chosen contact's display name.

Both platforms' system pickers mediate access without your app ever holding contacts
permission, so this plugin declares none — no permission prompt appears.

## Requirements

- `nativephp/mobile` ^3.0 or ^4.0
- iOS 15.0+, Android API 21+

## Installation

```bash
composer require smronju/nativephp-contacts-picker
php artisan vendor:publish --tag=nativephp-plugins-provider
php artisan native:plugin:register smronju/nativephp-contacts-picker
```

Then rebuild: `php artisan native:run`.

## Usage

```php
use Smronju\NativephpContactsPicker\Facades\ContactsPicker;

ContactsPicker::pick();
```

`pick()` is fire-and-forget: it only presents the picker. The result arrives
asynchronously via the `ContactPicked` event once the user finishes — picking a
contact can take arbitrarily long, so it can't be this call's return value.

## Listening for the Result

```php
use Native\Mobile\Attributes\On;
use Smronju\NativephpContactsPicker\Events\ContactPicked;

#[On(ContactPicked::class)]
public function handleContactPicked(?string $name = null): void
{
    if ($name !== null) {
        $this->person = $name;
    }
}
```

`$name` is `null` when the user cancels rather than picks someone.

The `= null` default on the listener parameter matters, even though the type is
already nullable: NativePHP's native-event dispatcher only supplies an argument for
payload keys actually present, and this plugin omits `name` entirely on cancel rather
than sending an explicit null (sending an explicit null would arrive as `''`, not
`null` — the dispatcher casts any *present* value to the parameter's declared type,
and PHP's `(string) null` is `''`). Without its own default, a listener parameter for
an omitted key gets no argument at all and throws `ArgumentCountError`.

## License

MIT
