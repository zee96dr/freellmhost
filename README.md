# FreeLLM Host (Android)

Runs [FreeLLMAPI](https://github.com/tashfeenahmed/freellmapi) on your phone and gives you
start/stop, a status light, the dashboard, and your API base URL in one app.

The server itself runs inside **Termux** (it needs Node 20+ and native SQLite). This app
sets it up and controls it.

## Build the APK
1. Create a new GitHub repo and push this folder.
2. Actions tab → "Build APK" runs automatically → download `FreeLLMHost-debug-apk`.
3. Unzip, install the APK.

## First-time setup on the phone
1. Install **Termux** from F-Droid or its GitHub releases (not Play Store).
2. In FreeLLM Host tap **Copy Termux prep command**, paste into Termux, Enter.
3. Tap **Run setup**, allow the Termux permission, wait for SETUP DONE (several minutes).
4. Tap **Start server**, then **Open dashboard**. Create your account, add provider keys
   (Groq, Google AI Studio, etc.), and generate the unified `freellmapi-…` key.
5. Use `http://127.0.0.1:3001/v1` as the base URL in any OpenAI-compatible app on the phone.

## Notes
- "Share on Wi-Fi" binds to 0.0.0.0. Only use on a network you trust. First account
  creation from another device needs the setup code printed in `~/freellmapi.log`.
- Turn off battery optimisation for Termux so Android doesn't kill the server.
- Logs: `~/freellmapi.log` in Termux. Update: tap Run setup again.
