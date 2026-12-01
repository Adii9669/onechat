# Android Input Box Implementation Plan

Source requirements and eight screenshots are in [Input Box Enhancement File](<../../../Documents/Obsidian Vault/Input Box Enhancement File.md>).

1. **Chat canvas and composer.** Keep the chat canvas black. Use neutral colors for the Attachment, Emoji, and Microphone buttons. Keep the microphone visible on an empty draft when the keyboard opens. Show Send when there is a message or attachment. Have the Emoji button focus the message field and open the Android keyboard, with quick emoji shortcuts available in the composer.
2. **Reply and edit.** Swipe a message right to reveal Reply and release to quote it. Continue holding after a right swipe to edit an eligible message you sent. Include equivalent actions in Message Options. Persist replies and edits on the server and deliver edits live. Limit edits to the sender’s plain text messages and validate that a reply points to a visible message in the same conversation.
3. **Attachment tray and permissions.** Keep Photos, Plan, Poll, and Files in the action bar. Show the media Android allows the app to read, show an access prompt when needed, and use Android’s file picker to grant access to individual documents. Request foreground location only when the user chooses to share their current location. Put the resulting map link in the draft for review before sending.
4. **Voice recording.** Keep the elapsed time, recording dot, and live waveform. Swipe left to highlight Discard and cancel on release. Swipe up to lock hands-free recording. Keep short unlocked holds silent and discard them automatically.
5. **Verification.** Test backend authorization, persistence, and event payloads. Compile Android and check the UI flows on a device where available, including keyboard behavior, gesture direction, permission denial, and switching conversations without retaining a reply or edit target.

The note’s “turn the recycle bin to read” is interpreted as turning the discard icon red. File access and location access are requested at their respective controls.
