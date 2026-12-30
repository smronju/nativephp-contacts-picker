package com.iou.plugins.contacts_picker

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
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
     * The `ACTION_PICK` intent grants a one-off read permission scoped to the exact
     * URI it returns, so — unlike querying the address book directly — this needs no
     * READ_CONTACTS permission at all, and this plugin declares none. See [PickPhone]
     * for why it picks a phone number rather than a contact.
     *
     * Returns immediately once the picker is launched; the chosen contact's name and
     * number (neither on cancel) arrive later via the ContactPicked event.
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
        registerForActivityResult(PickPhone()) { uri ->
            val (name, phone) = uri?.let { contactDetailsFor(it) } ?: (null to null)
            dispatch(name, phone)
        }

    fun pick() {
        picker.launch(null)
    }

    /**
     * Reads only the picked row itself. Anything else, even the same contact's other
     * rows, is outside the grant and throws without READ_CONTACTS.
     *
     * A refusal is logged and treated as a cancel: this runs inside the activity's
     * result delivery, where an uncaught exception takes the whole app down.
     */
    private fun contactDetailsFor(uri: Uri): Pair<String?, String?> =
        try {
            requireContext().contentResolver.query(
                uri,
                arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) to cursor.getString(1) else null
            } ?: (null to null)
        } catch (e: SecurityException) {
            Log.e(TAG, "The contacts provider refused the picked row", e)
            null to null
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

/**
 * Picks one phone number and returns its row, which carries the contact's name too.
 *
 * Picking a contact (`ActivityResultContracts.PickContact`) returns a row without the
 * number, and looking the number up afterwards needs READ_CONTACTS: that query threw a
 * SecurityException and crashed the app. The system picker lists only contacts that
 * have a number, and asks which one to use when there are several.
 */
private class PickPhone : ActivityResultContract<Void?, Uri?>() {
    override fun createIntent(context: Context, input: Void?): Intent =
        Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data.takeIf { resultCode == Activity.RESULT_OK }
}
