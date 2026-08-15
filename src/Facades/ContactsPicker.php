<?php

namespace Smronju\NativephpContactsPicker\Facades;

use Illuminate\Support\Facades\Facade;

/**
 * @method static void pick()
 *
 * @see \Smronju\NativephpContactsPicker\ContactsPicker
 */
class ContactsPicker extends Facade
{
    protected static function getFacadeAccessor(): string
    {
        return \Smronju\NativephpContactsPicker\ContactsPicker::class;
    }
}
