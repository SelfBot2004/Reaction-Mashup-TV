# Reaction Mashup TV — account sign-in design

## Goal

Provide a straightforward Android TV sign-in experience comparable to SmartTube's existing TV flow. The TV should display a QR code and a short user code, allowing the user to complete Google/YouTube authorisation on a phone or computer browser.

## User experience

### Sign-in screen
- Clearly show **Sign in with Google / YouTube**.
- Generate a fresh, short-lived user/device code through the supported authorisation flow.
- Display both a QR code and the human-readable sign-in URL/code.
- The QR code should open the exact authorised sign-in page for that session.
- Include a manual fallback: the user opens the displayed URL on their phone/computer and enters the code shown on the TV.
- Show clear states: generating code, waiting for approval, signed in, expired, cancelled and connection error.
- Poll or listen for authorisation completion using the supported flow; once approved, update the TV screen automatically.
- Provide a refresh/retry action when the code expires and a cancel/back action.
- Never require the user to type their Google password into Reaction Mashup TV.

### Account management
- Show which account is currently connected using only the account details returned and permitted by the authorised integration.
- Provide sign out and reconnect controls.
- If multiple account/profile support is available through the inherited SmartTube architecture, preserve it only after verifying that it works with the fork's application identity and current authorisation methods.
- Do not imply that signing in grants every possible Google API permission. Request only the scopes required for supported features and explain any additional permission separately.

## Technical and security requirements

- First inspect and reuse SmartTube's existing sign-in presenter, device-code flow, QR rendering and account/session handling wherever compatible. Avoid building a separate, weaker authentication system.
- The upstream TV UI already has a sign-in screen that displays a user code, QR image and sign-in URL, with a manual browser option. Treat this as the reference behaviour, then validate the full presenter/backend flow in the fork before claiming it works.
- Use only Google's supported OAuth/device authorisation methods and permitted YouTube integrations. Confirm the current flow is allowed for the app's client type and API policy before release; do not assume an old device-code flow remains available for every Google OAuth configuration.
- Do not collect, display, log or store Google passwords. Never ask the user to paste passwords or session cookies into the app.
- Keep access and refresh tokens out of logs, analytics, crash reports, screenshots and public repository files. Store credentials using Android's secure storage facilities and the strongest compatible protection available on the target Android TV version.
- Use HTTPS for authorisation and token exchanges. Validate state, expiry, response errors and account identity; handle cancellation and revoked access.
- Request least-privilege scopes. Do not request access to private account data or watch history unless a separate supported feature genuinely requires it and the user explicitly consents.
- Make sign-out clear local credentials and stop authenticated requests. Provide a reconnect path after revocation or expiry.
- Never hard-code client secrets in the APK or commit credentials/configuration to the public repository.
- Keep unauthenticated/basic playback available where possible; explain which features require sign-in rather than blocking the whole app.

## Testing and acceptance criteria

1. Start sign-in on a clean install and verify the QR and manual code point to the same valid authorisation session.
2. Complete authorisation on an Android phone and confirm the TV detects success without restarting.
3. Test code expiry, refresh, cancellation, network loss, denied consent and revoked access.
4. Verify tokens are not written to logs or exposed in repository/build artifacts.
5. Test sign-out and sign-in with a different account.
6. Verify the fork's application ID, OAuth client configuration, redirect handling and supported scopes are correct for release builds.
7. Confirm that the inherited SmartTube login UI and backend still work after branding and package identity changes.

## Implementation status

This is a product and security specification, not confirmation that login has been implemented or tested in the fork. The upstream SmartTube sign-in UI contains a QR-code/user-code screen and a manual browser action; the fork must be tested end-to-end with its own valid authorisation configuration before this feature is considered complete.
