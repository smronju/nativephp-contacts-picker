<?php

namespace Smronju\NativephpContactsPicker\Events;

use Illuminate\Foundation\Events\Dispatchable;
use Illuminate\Queue\SerializesModels;

/**
 * Dispatched after the system contact picker closes.
 *
 * `$name` is null when the user cancelled rather than picked someone — both
 * platforms report cancellation the same way, so there is nothing else to check.
 */
class ContactPicked
{
    use Dispatchable, SerializesModels;

    public function __construct(
        public ?string $name = null
    ) {}
}
