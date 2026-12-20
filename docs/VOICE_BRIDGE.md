# Native voice bridge (ChatGPT)

Status: implementation committed; APK and device behavior UNVERIFIED.
The live display.html is on the tablet, not in this repository. Mogador must integrate the following adapter into that page. No backend endpoint is assumed.

Only the top-level page at http://127.0.0.1:8765 can use MogadorNative. Feature detection is mandatory. Keep existing browser behavior outside the app.

```js
const nativeVoice = window.MogadorNative;
if (nativeVoice) {
  nativeVoice.onmessage = event => {
    const msg = JSON.parse(event.data);
    // Wire state, listening, idle, speaking, error to existing UI.
    // On result: pass msg.value to existing transcript handler exactly once.
    // Preserve existing wake-word, appliance and conversation-mode filters.
    // Do not invoke browser SpeechRecognition or speechSynthesis in native mode.
  };
  nativeVoice.postMessage(JSON.stringify({type: "hello"}));
}
function nativeCommand(type, args = {}) {
  nativeVoice?.postMessage(JSON.stringify({type, ...args}));
}
```

Commands: hello; start; stop; conversationMode {enabled:boolean}; alwaysListening {enabled:boolean}; speak {text:string}.
Events: state, listening, result, idle, speaking, error. Every event carries type, value, conversationMode, alwaysListening. The page owns routing of result to the existing backend and must synchronize button state with native events. Native code does not send transcripts to a guessed endpoint. Browser speech must be disabled when using native speech; the page must use speak for playback to enable echo suppression. Native recognition is foreground-only, repeated sessions rather than guaranteed continuous background listening. Speech provider may process audio remotely; verify provider and permissions on device.

Test: permission grant/denial; one-shot result; conversation toggle and existing filtering; always-listening on/off; TTS stops mic and resumes after completion; page reload; app pause/resume; no duplicate backend submission; external page/frame cannot access bridge. Record PASS/FAIL/UNVERIFIED. If WebView messaging is unsupported, show an explicit unavailable state. Do not expose credentials.
