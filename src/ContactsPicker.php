<?php

namespace Smronju\NativephpContactsPicker;

class ContactsPicker
{
    /**
     * Present the system contact picker.
     *
     * Fire-and-forget: the chosen contact's display name (or null if the user
     * cancelled) arrives asynchronously via the {@see Events\ContactPicked} event,
     * not as this call's return value — picking a contact can take arbitrarily long.
     */
    public function pick(): void
    {
        if (function_exists('nativephp_call')) {
            nativephp_call('ContactsPicker.Pick', '{}');
        }
    }
}
