# Erocore WhatsApp Assistant

Android notification-based personal assistant. It does not log in to WhatsApp or use unofficial session APIs.

## Build
Open this project in Android Studio, or run `gradle assembleDebug` with Android SDK 35 and Java 17.

## Setup
1. Install the APK.
2. Open the app and grant Notification Access in Android Settings.
3. Add exact sender display names to the allowlist, separated by commas.
4. Set a reply and delay, save, then enable automatic replies.
5. Test with a trusted contact first.

## Important limitations
- Works only when WhatsApp exposes a notification RemoteInput reply action.
- Group notifications, bundled notifications, muted chats, or notifications without reply actions may not be replyable.
- Sender matching uses the notification title and may vary by WhatsApp version/language.
- AI/Gemini is not connected in this build. It uses the locally configured reply text.
- Does not access View Once or disappearing media.
- Android battery optimization can limit background operation.
