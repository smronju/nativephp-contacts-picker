<?php

namespace Smronju\NativephpContactsPicker\Events;

use Illuminate\Foundation\Events\Dispatchable;
use Illuminate\Queue\SerializesModels;

/**
 * Dispatched after the system contact picker closes.
 *
 * `$name` and `$phone` are both null when the user cancelled rather than
 * picked someone — both platforms report cancellation the same way, so
 * there is nothing else to check. `$phone` is also null on a real pick when
 * the chosen contact has no phone number saved at all.
 */
class ContactPicked
{
    use Dispatchable, SerializesModels;

    public function __construct(
        public ?string $name = null,
        public ?string $phone = null,
    ) {}
}
