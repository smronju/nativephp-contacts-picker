package com.iou.plugins.contacts_picker

import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import com.nativephp.mobile.bridge.BridgeFunction
import com.nativephp.mobile.utils.NativeActionCoordinator
import org.json.JSONObject

/**
 * Namespace: "ContactsPicker.*"
 */
object ContactsPickerFunctions {

    /**
     * Present the system contact picker.
     *
     * The `ACTION_PICK` contact intent grants a one-off read permission scoped to the
     * URI it returns, so — unlike querying the address book directly — this needs no
     * READ_CONTACTS permission at all, and this plugin declares none.
     *
     * Returns immediately once the picker is launched; the chosen contact's name (or
     * null on cancel) arrives later via the ContactPicked event.
     */
    class Pick(private val activity: FragmentActivity) : BridgeFunction {
        override fun execute(parameters: Map<String, Any>): Map<String, Any> {
            // Bridge functions run off the main thread, but FragmentManager
            // transactions and ActivityResultLauncher.launch() both assert they're
            // on the fragment host's main thread and throw otherwise — confirmed
            // on-device: "Must be called from main thread of fragment host".
            activity.runOnUiThread {
                ContactsPickerCoordinator.install(activity).pick()
            }

            return mapOf("success" to true)
        }
    }
}

/**
 * Headless Fragment hosting the contact-picker launcher.
 *
 * `registerForActivityResult` must run before its owner reaches STARTED, which rules
 * out registering inside [ContactsPickerFunctions.Pick.execute] — that runs long
 * after the app has started. Installing a dedicated Fragment that registers the
 * launcher in its own initializer, the same way NativePHP's core
 * `NativeActionCoordinator` hosts its file picker, sidesteps that.
 */
class ContactsPickerCoordinator : Fragment() {

    private val picker =
        registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
            val (name, phone) = uri?.let { contactDetailsFor(it) } ?: (null to null)
            dispatch(name, phone)
        }

    fun pick() {
        picker.launch(null)
    }

    /**
     * The picked URI only ever identifies a contact, not a specific phone
     * number, so the number (when there is one) takes a second query against
     * `CommonDataKinds.Phone` keyed by the contact's own `_ID` — the first
     * number on file, since the picker itself doesn't ask which to use.
     */
    private fun contactDetailsFor(uri: Uri): Pair<String?, String?> {
        val contactProjection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.HAS_PHONE_NUMBER,
        )

        val contact = requireContext().contentResolver.query(uri, contactProjection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return null to null
            }

            Triple(
                cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)),
                cursor.getInt(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER)) > 0,
            )
        } ?: return null to null

        val (contactId, name, hasPhone) = contact

        if (!hasPhone) {
            return name to null
        }

        val phone = requireContext().contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

        return name to phone
    }

    private fun dispatch(name: String?, phone: String?) {
        // Omit a key entirely rather than sending an explicit JSON null: the
        // PHP-side #[On] dispatcher casts any *present* payload value to the
        // listener parameter's declared type, and `(string) null` in PHP is
        // `''`, not `null` — an absent key is what makes the nullable
        // parameter's own default (`null`) apply instead.
        val payload = JSONObject().apply {
            if (name != null) {
                put("name", name)
            }
            if (phone != null) {
                put("phone", phone)
            }
        }

        NativeActionCoordinator.dispatchEvent(
            requireActivity() as FragmentActivity,
            "Smronju\\NativephpContactsPicker\\Events\\ContactPicked",
            payload.toString()
        )
    }

    companion object {
        private const val TAG = "ContactsPickerCoordinator"

        fun install(activity: FragmentActivity): ContactsPickerCoordinator =
            activity.supportFragmentManager.findFragmentByTag(TAG) as? ContactsPickerCoordinator
                ?: ContactsPickerCoordinator().also {
                    activity.supportFragmentManager.beginTransaction()
                        .add(it, TAG)
                        .commitNowAllowingStateLoss()
                }
    }
}
