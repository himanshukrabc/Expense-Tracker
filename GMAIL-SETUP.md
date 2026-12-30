# Gmail card-alert imports

Gmail import supports SBI Card purchase alerts from `onlinesbicard@sbicard.com` with a Transaction Alert subject. Import is user-triggered from the Import tab; it is not a background email-notification listener. Existing SMS capture continues independently.

## One-time Google Cloud setup

1. Create or select your Google Cloud project and enable Gmail API.
2. Configure Google Auth Platform branding and audience. For personal testing, use External / Testing and add your Google account as a test user.
3. Add the scope `https://www.googleapis.com/auth/gmail.readonly` in Data Access.
4. Create an **Android** OAuth client for package `com.example.expensetracker` and the SHA-1 fingerprint shown by **Import → Gmail → Setup**. The current debug signing fingerprint is:

   `F1:06:A9:1B:F6:E1:EB:2B:20:57:0E:EB:36:6F:4C:AD:B1:07:2D:37`

5. On the phone, tap Connect Gmail, select your account, and grant read-only access. Choose a start date and tap Import emails.

The Android Authorization API identifies this installed build by its package and signing certificate; no client secret or refresh token is embedded in the APK. Register the correct signing certificate for each release build. [Android authorization setup](https://developer.android.com/identity/authorization)

Gmail read-only is a restricted OAuth scope and public distribution can require verification. The permission covers mailbox reads; the app's sender and subject filters narrow its own requests, not the underlying Google permission. [Gmail scope documentation](https://developers.google.com/workspace/gmail/api/auth/scopes)

## Behavior

- Google handles authorization. The app uses short-lived access tokens in memory and renews access through Google Play services on each user-triggered import. Only the selected mailbox address, import date, and status summary are saved in preferences.
- Only matching bank-alert messages are requested. The app decodes plain text / HTML MIME bodies, without fetching attachments, remote images, links, or tracking pixels. Email text is never rendered in a WebView.
- Parsing targets the purchase sentence; footer offers, statements, OTPs, and card repayments aren't imported as purchases. Only INR purchase alerts in the supported SBI template are currently recognized.
- Transactions use the purchase date from the alert, saved name/category rules, and New / Approve. Original email is retained in transaction details. Card purchases use spending categories; they aren't automatically tagged CC. Existing card-bill repayment handling is unchanged.
- Gmail mailbox + message ID makes imports idempotent, including after approval and user deletion. Unsupported IDs can be retried after parser improvements.
- Possible SMS/email matches without a strong reference are retained as new, excluded transactions with a Possible duplicate note. Review the evidence and include legitimate separate purchases explicitly. No existing transaction is overwritten.
- Room migration 5→6 adds source metadata and an email-import ledger. Existing values, names, categories, treatments, and review flags are retained.

The connected Gmail tool in this development chat does not authorize the Android app. Live phone sign-in and import require completing the Cloud setup above. Automated tests use synthetic email fixtures and fake transport responses; no private emails or account credentials belong in the repository.
