# KeyTap Vault — User Guide

![KeyTap Vault Feature Banner](images/playstore-feature-graphic.png)

**KeyTap Vault** *(by Craftbeers.app)* turns your Android phone into a fingerprint-protected, hardware-encrypted **Bluetooth keyboard** for your Windows PC. Store up to **9 frequently used passwords** offline on your phone and type them directly into any Windows login screen or application—without installing any software or drivers on your PC.

![How KeyTap Vault Works](images/guide-how-it-works.png)

---

## 1. Requirements

| Requirement | Details |
| :--- | :--- |
| **Android Device** | Android 9.0 (API 28) or newer with Bluetooth and an enrolled fingerprint / strong biometric sensor |
| **Host Computer** | Windows 10 or Windows 11 PC with Bluetooth |
| **Keyboard Layout** | US QWERTY layout on Windows (printable ASCII `0x20–0x7E`, Tab, and Enter) |
| **PC Software** | **None required** — Windows recognizes your phone as a standard Bluetooth HID keyboard |

---

## 2. First-Time Vault Setup

1. Open **KeyTap Vault**.
2. Tap **Set Up Fingerprint Vault** and scan your fingerprint when prompted.
3. Android generates a unique 256-bit hardware-backed encryption key inside your phone's secure keystore and creates your empty 9-slot encrypted vault.

> **Important:** KeyTap Vault is 100% offline and never backs up your vault to the cloud. If you uninstall the app or change/remove your device's enrolled fingerprints in Android Settings, Android permanently invalidates the hardware key to protect your secrets, and you will need to reset the vault and re-enter your slots.

---

## 3. First-Time Bluetooth Setup (Phone + Windows 10/11)

![First-Time Bluetooth Setup Walkthrough](images/guide-bluetooth-setup.png)

You only need to pair your phone and Windows PC **once**. No drivers or Windows software are required—Windows treats your phone as a standard Bluetooth keyboard.

### Before You Start
- Turn **Bluetooth ON** on both your Android phone and your Windows PC.
- Keep **KeyTap Vault unlocked** on your phone during pairing so Windows detects its Bluetooth HID keyboard service immediately.
- **Good to know:** Windows will display your **phone's own Bluetooth name** (for example, `Galaxy S26 Ultra` or `Pixel 9`), **not** `"KeyTap Vault"`. The exact name to look for is shown inside the **Connect Windows PC** sheet.

### Step-by-Step First-Time Pairing
1. **Open the PC Picker (On Phone):** Unlock **KeyTap Vault** with your fingerprint and tap **Connect PC**.
2. **Allow Bluetooth Permissions (On Phone):** On Android 12+, tap **Allow** when prompted for **Nearby Devices** so KeyTap Vault can act as a Bluetooth keyboard.
3. **Make Your Phone Discoverable (On Phone):** Tap **Make Discoverable** and confirm the Android dialog (makes your phone visible for 2 minutes).
4. **Add Device on Windows (On PC):**
   - **Windows 11:** Open **Settings → Bluetooth & devices → Add device → Bluetooth**.
   - **Windows 10:** Open **Settings → Devices → Bluetooth & other devices → Add Bluetooth or other device → Bluetooth**.
5. **Select Your Phone & Confirm PIN:** Click your phone's Bluetooth name in Windows, verify the matching 6-digit PIN on both screens, and tap **Pair / Connect** on both devices.
6. **Automatic Connection:** As soon as pairing completes, **KeyTap Vault** automatically detects the new computer, connects as its Bluetooth keyboard, closes the Connect sheet, and shows your PC name in green (**Connected as keyboard**).

### Already Paired to Your PC Previously?
- If your phone and Windows PC were already paired before installing KeyTap Vault, open **Connect PC** and simply tap your computer under **Paired Computers**.
- *Tip:* If your PC was paired long ago (e.g., for Phone Link or file transfer) and Windows refuses the keyboard connection, remove/forget the phone once in Windows Bluetooth settings (and forget the PC in Android Bluetooth settings), then re-pair while **KeyTap Vault** is open so Windows caches the HID Keyboard profile cleanly.

### Daily Reconnection & Switching PCs
- **Auto-reconnect:** Once connected to a computer, **KeyTap Vault** remembers that computer and silently reconnects whenever you unlock the vault.
- **One computer at a time:** KeyTap Vault connects to **one host computer at a time**. The picker filters paired devices to **Computers only** so earbuds, speakers, and watches stay out of the way.
  - *Tip:* If a generic USB Bluetooth dongle on Windows doesn't report the computer device class, tap **"PC not listed? Show other paired devices"** at the bottom of the Connect PC sheet.
- **Disconnect / Switch PC:** Tap **Disconnect** on the green status card, then tap **Connect PC** and pick another computer.

---

## 4. Managing Your 9 Password Slots

<img src="images/guide-vault-demo.png" alt="KeyTap Vault 9-Slot Pad connected to DESKTOP-WIN11" width="320" />

The main vault displays a **3×3 grid** (Slots `1` through `9`):

- **Add a slot:** Tap any **Empty (`+`)** tile.
- **Edit a slot:** Tap the **pencil icon** in the top-right corner of any configured tile.
- **Fields available:**
  - **Button Label:** A short name shown on the tile (up to 24 characters, e.g., `Windows Login`, `VPN`, `Work Email`).
  - **Password:** Stored encrypted with AES-256-GCM. Use the eye icon to toggle visibility while editing. Plaintext passwords are never shown on the main grid.
  - **Press Enter after typing:** Optional toggle that sends the `Enter` key automatically after typing the password. *(Recommended OFF for high-risk slots if you want an extra check before submitting.)*
- **Clear a slot:** Open the slot editor and tap **Clear**.

---

## 5. Typing Passwords to Your PC

1. Confirm your PC name appears in the green banner (**Connected as keyboard**).
2. Click your mouse cursor into the password field on Windows.
3. Check for the amber **Caps Lock warning banner**—KeyTap Vault monitors Windows keyboard LEDs and warns you immediately if Caps Lock is turned on.
4. Tap the desired slot tile (`1`–`9`) on your phone.
5. The tile shows **Typing...** while sending keystrokes, followed by a **1-second green "Sent" cooldown lock** to prevent accidental double-taps.

---

## 6. Sending Temporary Text Blocks to Your PC

<img src="images/guide-send-text-demo.png" alt="Send Text to PC modal sitting cleanly above the soft keyboard" width="320" />

Need to transfer a URL, code snippet, one-time token, or paragraph from your phone to Windows without saving it in a password slot?

1. Tap **Send Text Block to PC** at the bottom of the main screen.
2. Type or paste your multiline text into the scrollable input box.
   - Common pasted punctuation (CRLF line endings, smart quotes `“”`/`‘’`, dashes `–`/`—`, non-breaking spaces) is automatically normalized to standard ASCII.
3. Make sure your cursor is in the target window on Windows, then tap **Send to PC**.
4. The modal closes immediately and discards the temporary text (it is never saved to disk).
5. Watch the live **`%` progress bar** and character counter on the main screen.
   - **Do not switch windows on your PC** until the transfer reaches 100%.
   - Tap **Stop** at any time to immediately cancel typing mid-stream (all keys are cleanly released).

---

## 7. Security & Auto-Lock Controls

- **Tunable Idle Auto-Lock (`60s` / `120s` / `240s`):** Tap the timer button in the top bar next to **Lock** to cycle between `60s`, `120s`, and `240s`. Your choice is saved automatically. The countdown resets on every touch or typing action and never interrupts an active transfer.
- **Instant Manual Lock:** Tap **Lock** in the top-right corner at any time to immediately wipe decrypted keys from memory.
- **Background Auto-Lock:** Switching away from KeyTap Vault or locking your phone screen immediately locks the vault and zeroes the encryption key in RAM.
- **Screenshot & Recents Protection:** Android's `FLAG_SECURE` prevents screenshots, screen recordings, and app-switcher thumbnails.

---

## 8. Troubleshooting

| Issue | Resolution |
| :--- | :--- |
| **PC isn't listed under Paired Computers** | Ensure your phone is paired in Windows **Settings → Bluetooth & devices**. If paired via a generic USB dongle, tap *"PC not listed? Show other paired devices"* at the bottom of the Connect PC sheet. |
| **Wrong symbols or inverted case typed on Windows** | Verify your Windows keyboard layout is set to **US QWERTY** and check that **Caps Lock** is off on your PC. |
| **"Unsupported characters" error when saving/sending** | Only standard printable US ASCII characters (plus spaces, tabs, and newlines for text blocks) can be sent over a US HID keyboard layout. Remove emojis or non-ASCII symbols (`£`, `€`, etc.). |
| **"Key invalidated" warning on launch** | Android invalidates hardware-bound biometric keys whenever fingerprints are added or removed in system Settings. Tap **Reset Vault & Start Fresh** to generate a new key and re-enter your slots. |
| **Bluetooth keyboard won't reconnect after PC sleep** | Wake your Windows PC, make sure Bluetooth is enabled on both devices, then tap **Connect PC** and select your computer. If needed, toggle Bluetooth off and back on on your phone. |
| **Windows paired to phone, but keystrokes don't appear** | Remove the phone from Windows Bluetooth settings and remove the PC from Android Bluetooth settings, then re-pair while **KeyTap Vault** is open and unlocked so Windows registers the HID Keyboard service. |
