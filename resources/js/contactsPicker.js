/**
 * ContactsPicker Plugin for NativePHP Mobile
 *
 * Not used by IOU itself (it's a native-UI-only app, no web view), but kept so the
 * plugin works from a web-view context too, per NativePHP plugin conventions.
 *
 * @example
 * import { contactsPicker } from '@smronju/nativephp-contacts-picker';
 *
 * await contactsPicker.pick();
 * // listen for the "Smronju\NativephpContactsPicker\Events\ContactPicked" native event for the result
 */

const baseUrl = '/_native/api/call';

/**
 * Internal bridge call function
 * @private
 */
async function bridgeCall(method, params = {}) {
    const response = await fetch(baseUrl, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'X-CSRF-TOKEN': document.querySelector('meta[name="csrf-token"]')?.content || ''
        },
        body: JSON.stringify({ method, params })
    });

    const result = await response.json();

    if (result.status === 'error') {
        throw new Error(result.message || 'Native call failed');
    }

    const nativeResponse = result.data;
    if (nativeResponse && nativeResponse.data !== undefined) {
        return nativeResponse.data;
    }

    return nativeResponse;
}

/**
 * Present the system contact picker. Fire-and-forget — the chosen contact's name
 * arrives via the ContactPicked native event, not this call's return value.
 * @returns {Promise<any>}
 */
export async function pick() {
    return bridgeCall('ContactsPicker.Pick');
}

/**
 * ContactsPicker namespace object
 */
export const contactsPicker = {
    pick
};

export default contactsPicker;
