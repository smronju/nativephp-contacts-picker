## smronju/nativephp-contacts-picker

Presents the system contact picker (iOS `CNContactPickerViewController`, Android the
system contacts picker via `ACTION_PICK`) and returns the chosen contact's name and
phone number. No contacts permission is required on either platform — both pickers
are system-mediated.

### Installation

```bash
composer require smronju/nativephp-contacts-picker
php artisan vendor:publish --tag=nativephp-plugins-provider
php artisan native:plugin:register smronju/nativephp-contacts-picker
```

### PHP Usage

Use the `ContactsPicker` facade:

@verbatim
<code-snippet name="Presenting the contact picker" lang="php">
use Smronju\NativephpContactsPicker\Facades\ContactsPicker;

ContactsPicker::pick();
</code-snippet>
@endverbatim

`pick()` is fire-and-forget: it only presents the picker. The result arrives
asynchronously via the `ContactPicked` event once the user finishes.

### Available Methods

- `ContactsPicker::pick()`: Present the system contact picker.

### Events

- `ContactPicked`: Listen with `#[On(ContactPicked::class)]`. Carries two properties,
  `?string $name` and `?string $phone` — both `null` when the user cancels rather
  than picks someone. `$phone` is also `null` on a real pick when the chosen contact
  has no phone number saved at all; when it does, it's the first number on file (the
  picker itself doesn't ask which to use).

@verbatim
<code-snippet name="Listening for the picked contact" lang="php">
use Native\Mobile\Attributes\On;
use Smronju\NativephpContactsPicker\Events\ContactPicked;

#[On(ContactPicked::class)]
public function handleContactPicked(?string $name = null, ?string $phone = null): void
{
    if ($name !== null) {
        $this->person = $name;
    }

    if ($phone !== null) {
        $this->phone = $phone;
    }
}
</code-snippet>
@endverbatim

Each listener parameter's own `= null` default matters, even though the type is
already nullable: the native event dispatcher only supplies an argument for payload
keys actually present, and this plugin omits a key entirely rather than sending it
as an explicit null (an explicit null would arrive as `''`, not `null` — the
dispatcher casts any *present* value to the parameter's declared type).
