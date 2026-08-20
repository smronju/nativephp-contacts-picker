import Foundation
import UIKit
import Contacts
import ContactsUI

// MARK: - ContactsPicker Function Namespace

/// Namespace: "ContactsPicker.*"
enum ContactsPickerFunctions {

    // MARK: - ContactsPicker.Pick

    /// Present the system contact picker.
    ///
    /// `CNContactPickerViewController` is a system view controller — unlike reading
    /// the address book directly via `CNContactStore`, presenting it needs no
    /// `NSContactsUsageDescription` or runtime permission at all, so this plugin
    /// declares none.
    ///
    /// Returns immediately once the picker is on screen; the chosen contact's name
    /// (or nil on cancel) arrives later via the ContactPicked event, once the user
    /// finishes interacting with the picker.
    class Pick: BridgeFunction {
        func execute(parameters: [String: Any]) throws -> [String: Any] {
            var success = false
            let semaphore = DispatchSemaphore(value: 0)

            DispatchQueue.main.async {
                guard let windowScene = UIApplication.shared.connectedScenes.first as? UIWindowScene,
                      let rootViewController = windowScene.windows.first?.rootViewController else {
                    semaphore.signal()
                    return
                }

                var topVC = rootViewController
                while let presented = topVC.presentedViewController {
                    topVC = presented
                }

                let picker = CNContactPickerViewController()
                picker.delegate = ContactPickerDelegate.shared

                topVC.present(picker, animated: true) {
                    success = true
                    semaphore.signal()
                }
            }

            _ = semaphore.wait(timeout: .now() + 2)

            return BridgeResponse.success(data: ["success": success])
        }
    }
}

// MARK: - Contact Picker Delegate

/// Retains the picker's delegate for the life of the app.
///
/// `CNContactPickerViewController.delegate` is a weak reference — a delegate scoped
/// to the `Pick` function call would be deallocated the instant `execute()` returns,
/// before the user has picked anything.
final class ContactPickerDelegate: NSObject, CNContactPickerDelegate {
    static let shared = ContactPickerDelegate()

    private override init() {
        super.init()
    }

    func contactPicker(_ picker: CNContactPickerViewController, didSelect contact: CNContact) {
        // The system picker hands back a full CNContact for whichever one the
        // user chose — no extra fetch or CNContactStore access needed to read
        // its phone numbers, same one-off grant that avoids needing
        // NSContactsUsageDescription at all. The first number on file, since
        // the picker itself doesn't ask which to use.
        dispatch(name: CNContactFormatter.string(from: contact, style: .fullName), phone: contact.phoneNumbers.first?.value.stringValue)
    }

    func contactPickerDidCancel(_ picker: CNContactPickerViewController) {
        dispatch(name: nil, phone: nil)
    }

    private func dispatch(name: String?, phone: String?) {
        // Omit a key entirely rather than sending an explicit null: the
        // PHP-side #[On] dispatcher casts any *present* payload value to the
        // listener parameter's declared type, and `(string) null` in PHP is
        // `''`, not `null` — an absent key is what makes the nullable
        // parameter's own default (`null`) apply instead.
        var payload: [String: Any] = [:]
        if let name = name {
            payload["name"] = name
        }
        if let phone = phone {
            payload["phone"] = phone
        }

        DispatchQueue.main.async {
            LaravelBridge.shared.send?(
                "Smronju\\NativephpContactsPicker\\Events\\ContactPicked",
                payload
            )
        }
    }
}
