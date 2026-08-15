<?php

namespace Smronju\NativephpContactsPicker;

use Illuminate\Support\ServiceProvider;

class ContactsPickerServiceProvider extends ServiceProvider
{
    public function register(): void
    {
        $this->app->singleton(ContactsPicker::class, function () {
            return new ContactsPicker;
        });
    }
}
