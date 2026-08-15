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
            dispatch(uri?.let { displayNameFor(it) })
        }

    fun pick() {
        picker.launch(null)
    }

    private fun displayNameFor(uri: Uri): String? {
        val projection = arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)

        return requireContext().contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun dispatch(name: String?) {
        // Omit the key entirely rather than sending an explicit JSON null: the
        // PHP-side #[On] dispatcher casts any *present* payload value to the
        // listener parameter's declared type, and `(string) null` in PHP is
        // `''`, not `null` — an absent key is what makes the nullable
        // parameter's own default (`null`) apply instead.
        val payload = JSONObject().apply {
            if (name != null) {
                put("name", name)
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
