// Make reminders fire on time even when the phone is asleep and the app is closed:
// schedule them as "alarm clock" alarms, which Android and most phone makers do not delay.
// Runs after npm install; safe to run more than once.
import { readFileSync, writeFileSync, existsSync } from 'node:fs';

const f = 'node_modules/@capacitor/local-notifications/android/src/main/kotlin/com/capacitorjs/plugins/localnotifications/LocalNotificationManager.kt';
if (!existsSync(f)) process.exit(0);
let s = readFileSync(f, 'utf8');
if (s.includes('setAlarmClock')) process.exit(0);
const old = 'alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent)';
if (!s.includes(old)) { console.warn('patch-ln: anchor not found'); process.exit(0); }
s = s.replace(old,
  'run {\n' +
  '                    val showIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()\n' +
  '                    val showPending = PendingIntent.getActivity(context, 0, showIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)\n' +
  '                    try {\n' +
  '                        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, showPending), pendingIntent)\n' +
  '                    } catch (e: Exception) {\n' +
  '                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent)\n' +
  '                    }\n' +
  '                }');
writeFileSync(f, s);
console.log('patch-ln: reminders scheduled as alarm clocks');
