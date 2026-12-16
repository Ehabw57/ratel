package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.quran.QuranRepository
import com.example.data.quran.displayText
import com.example.data.user.UserRepository
import kotlin.random.Random

class QuranReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val userRepository = UserRepository(context)
        val quranRepository = QuranRepository(context)

        val currentRange = userRepository.getCurrentRange() ?: return Result.success()

        val verses = quranRepository.getVersesInRange(
            currentRange.startSurahId,
            currentRange.startAyahNum,
            currentRange.endSurahId,
            currentRange.endAyahNum
        )

        if (verses.isEmpty()) return Result.success()

        // Pick random ayah, avoiding the very last ayah in range (FR-42)
        val candidateVerses = if (verses.size > 1) verses.dropLast(1) else verses
        val targetVerse = candidateVerses[Random.nextInt(candidateVerses.size)]

        val surah = quranRepository.getSurahById(targetVerse.surahId)
        val surahName = surah?.name ?: ""
        val verseText = targetVerse.displayText()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "ratil_reminder_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "تذكير رتل للقرآن",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "إشعارات تذكير بحفظ الآيات القرآنية"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("target_surah", targetVerse.surahId)
            putExtra("target_ayah", targetVerse.number)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            targetVerse.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationTitle = if (surahName.isNotEmpty()) "سورة $surahName · آية ${targetVerse.number}" else "رتل"

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF14422D.toInt())
            .setContentTitle(notificationTitle)
            .setContentText(verseText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(verseText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(1001, notification)

        return Result.success()
    }
}
