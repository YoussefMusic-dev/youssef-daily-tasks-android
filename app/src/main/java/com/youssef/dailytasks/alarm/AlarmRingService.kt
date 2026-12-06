package com.youssef.dailytasks.alarm

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.youssef.dailytasks.appContainer
import com.youssef.dailytasks.data.AlarmSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The ringing itself: a foreground service that plays the alarm tone through the
 * phone speaker at alarm volume, vibrates, and keeps the device awake until the
 * user stops or snoozes it. Runs whether the app is open, backgrounded or closed.
 */
class AlarmRingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var previousAlarmVolume: Int = -1
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AlarmNotifier.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
        val taskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(EXTRA_TASK_TITLE) ?: "Reminder"

        // Foreground immediately: Android gives a started foreground service only a
        // few seconds to post its notification before it kills the process.
        val notification = AlarmNotifier.ringingNotification(this, alarmId, taskId, title)
        ServiceCompat.startForeground(
            this,
            AlarmNotifier.NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            else 0
        )

        if (!started) {
            started = true
            acquireWakeLock()
            scope.launch { startAudio(appContainer.settings.current()) }
        }
        openAlarmScreen(alarmId, taskId, title)
        return START_NOT_STICKY
    }

    private fun startAudio(settings: AlarmSettings) {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        if (settings.raiseVolumeToMax) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            previousAlarmVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
            audio.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audio.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0
            )
        }

        val uri = resolveRingtoneUri(settings.ringtoneUri)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(this@AlarmRingService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (error: Exception) {
            Log.w(TAG, "MediaPlayer could not play $uri, falling back to RingtoneManager", error)
            player = null
            runCatching {
                fallbackRingtone = RingtoneManager.getRingtone(this, uri)?.apply {
                    audioAttributes = attributes
                    play()
                }
            }
        }

        if (settings.vibrationEnabled) {
            val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = device
            val pattern = longArrayOf(0, 800, 600)
            val effect = VibrationEffect.createWaveform(pattern, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                device.vibrate(
                    effect,
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM)
                )
            } else {
                device.vibrate(effect, attributes)
            }
        }
    }

    private fun resolveRingtoneUri(configured: String?): Uri {
        val fromSettings = configured?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        return fromSettings ?: fallback
    }

    private fun openAlarmScreen(alarmId: Long, taskId: Long, title: String) {
        val intent = AlarmActivity.intent(this, alarmId, taskId, title)
        try {
            startActivity(intent)
        } catch (blocked: Exception) {
            // Background activity starts can be refused; the full-screen intent on the
            // notification is the supported path and will open the same screen.
            Log.i(TAG, "Direct activity start refused, relying on full-screen intent", blocked)
        }
    }

    private fun acquireWakeLock() {
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DailyTasks:alarm").apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MILLIS)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopAudio() {
        runCatching {
            player?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        player = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        if (previousAlarmVolume >= 0) {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            runCatching { audio.setStreamVolume(AudioManager.STREAM_ALARM, previousAlarmVolume, 0) }
            previousAlarmVolume = -1
        }
    }

    override fun onDestroy() {
        stopAudio()
        releaseWakeLock()
        AlarmNotifier.cancel(this)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmRingService"
        private const val WAKE_LOCK_TIMEOUT_MILLIS = 10L * 60L * 1000L
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_TITLE = "task_title"

        fun startIntent(context: Context, alarmId: Long, taskId: Long, title: String): Intent =
            Intent(context, AlarmRingService::class.java).apply {
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TASK_TITLE, title)
            }

        fun start(context: Context, alarmId: Long, taskId: Long, title: String) {
            ContextCompat.startForegroundService(context, startIntent(context, alarmId, taskId, title))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmRingService::class.java))
        }

        fun snoozePendingIntent(context: Context, alarmId: Long, taskId: Long): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                (alarmId and 0xFFFFFF).toInt() + 3_000_000,
                AlarmActionReceiver.snoozeIntent(context, alarmId, taskId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
