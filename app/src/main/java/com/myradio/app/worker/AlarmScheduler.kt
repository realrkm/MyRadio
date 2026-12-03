package com.myradio.app.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.myradio.app.MainActivity
import com.myradio.app.data.model.RadioAlarm
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_RADIO_ALARM = "com.myradio.app.ACTION_RADIO_ALARM"
    const val EXTRA_STATION_ID = "extra_alarm_station_id"
    const val EXTRA_STATION_NAME = "extra_alarm_station_name"

    fun scheduleAlarm(context: Context, alarm: RadioAlarm) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, alarm)

        if (!alarm.enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerAtMillis = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelAlarm(context: Context, alarm: RadioAlarm) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, alarm))
    }

    private fun buildPendingIntent(context: Context, alarm: RadioAlarm): PendingIntent {
        val intent = Intent(context, RadioAlarmReceiver::class.java).apply {
            action = ACTION_RADIO_ALARM
            putExtra(EXTRA_STATION_ID, alarm.stationId)
            putExtra(EXTRA_STATION_NAME, alarm.stationName)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class RadioAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AlarmScheduler.ACTION_RADIO_ALARM) {
            val stationId = intent.getStringExtra(AlarmScheduler.EXTRA_STATION_ID).orEmpty()
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(AlarmScheduler.EXTRA_STATION_ID, stationId)
            }
            context.startActivity(launchIntent)
        }
    }
}
