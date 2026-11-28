package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.i18n.stringsFor
import com.example.core.model.AppLanguage
import com.example.core.model.ReminderEventType
import com.example.core.util.DateUtils

object NotificationHelper {

    const val CHANNEL_DEADLINES = "jobtrack_deadlines"
    const val CHANNEL_EXAMS = "jobtrack_exams"
    const val EXTRA_NAV_JOB_ID = "extra_nav_job_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val deadlineChannel = NotificationChannel(
                CHANNEL_DEADLINES,
                "Application & Admit Card Deadlines",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for upcoming job application and admit card collection deadlines"
                enableVibration(true)
            }
            val examChannel = NotificationChannel(
                CHANNEL_EXAMS,
                "Examination Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for upcoming job examinations"
                enableVibration(true)
            }
            manager.createNotificationChannel(deadlineChannel)
            manager.createNotificationChannel(examChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildReminderContent(
        language: AppLanguage,
        eventType: ReminderEventType,
        organizationName: String,
        positionTitle: String,
        eventDate: String,
        daysBefore: Int,
        examTypeLabel: String? = null,
        examTime: String? = null,
        venue: String? = null
    ): Pair<String, String> {
        val strings = stringsFor(language)
        val formattedDate = DateUtils.formatDisplayDate(eventDate, language)
        val whenText = when (daysBefore) {
            0 -> strings.todayLabel
            1 -> strings.tomorrowLabel
            else -> strings.daysLeft(daysBefore.toLong())
        }

        return when (eventType) {
            ReminderEventType.APPLICATION_DEADLINE -> {
                val title = if (language == AppLanguage.BN) {
                    "আবেদনের শেষ সময়: $whenText"
                } else {
                    "Application Deadline ($whenText)"
                }
                val body = "$organizationName — $positionTitle ($formattedDate)"
                title to body
            }
            ReminderEventType.ADMIT_CARD_DEADLINE -> {
                val title = if (language == AppLanguage.BN) {
                    "প্রবেশপত্র সংগ্রহের শেষ সময়: $whenText"
                } else {
                    "Admit Card Deadline ($whenText)"
                }
                val body = "$organizationName — $positionTitle ($formattedDate)"
                title to body
            }
            ReminderEventType.EXAM_DATE -> {
                val examTag = examTypeLabel ?: strings.eventTypeExamDate
                val title = if (language == AppLanguage.BN) {
                    "$examTag পরীক্ষা: $whenText"
                } else {
                    "$examTag Exam ($whenText)"
                }
                val timePart = if (!examTime.isNullOrBlank()) " • ${DateUtils.formatDisplayTime(examTime, language)}" else ""
                val venuePart = if (!venue.isNullOrBlank()) " • $venue" else ""
                val body = "$organizationName — $positionTitle ($formattedDate$timePart$venuePart)"
                title to body
            }
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        jobId: Long,
        eventType: ReminderEventType,
        title: String,
        message: String
    ): Boolean {
        createChannels(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_JOB_ID, jobId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (eventType == ReminderEventType.EXAM_DATE) {
            CHANNEL_EXAMS
        } else {
            CHANNEL_DEADLINES
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
