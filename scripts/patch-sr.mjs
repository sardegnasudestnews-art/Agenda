// Give the Android speech recognizer more time before it decides you have finished talking.
// Runs after npm install; safe to run more than once.
import { readFileSync, writeFileSync, existsSync } from 'node:fs';

const f = 'node_modules/@capacitor-community/speech-recognition/android/src/main/java/com/getcapacitor/community/speechrecognition/SpeechRecognition.java';
if (!existsSync(f)) process.exit(0);
let s = readFileSync(f, 'utf8');
const mark = 'EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS';
if (!s.includes(mark)) {
  const anchor = 'intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, partialResults);';
  if (!s.includes(anchor)) { console.warn('patch-sr: anchor not found'); process.exit(0); }
  s = s.replace(anchor, anchor +
    '\n        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);' +
    '\n        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);');
  writeFileSync(f, s);
  console.log('patch-sr: silence timeout set to 3 s');
}
