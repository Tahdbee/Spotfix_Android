package com.mobappdev.spotfix.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.mobappdev.spotfix.R;
import com.mobappdev.spotfix.activities.ReportDetailActivity;
import com.mobappdev.spotfix.data.AuthHelper;
import com.mobappdev.spotfix.models.User;

public final class NotificationHelper {

    public static final String CHANNEL_COMPLAINTS = "channel_complaints";
    public static final String CHANNEL_COMMENTS = "channel_comments";
    public static final String CHANNEL_STATUS = "channel_status";

    private NotificationHelper() {
    }

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;

            NotificationChannel complaintsChannel = new NotificationChannel(
                    CHANNEL_COMPLAINTS,
                    "Pengaduan Baru / Complaints",
                    NotificationManager.IMPORTANCE_HIGH
            );
            complaintsChannel.setDescription("Notifikasi untuk pengaduan baru yang masuk");

            NotificationChannel commentsChannel = new NotificationChannel(
                    CHANNEL_COMMENTS,
                    "Komentar & Follow-up",
                    NotificationManager.IMPORTANCE_HIGH
            );
            commentsChannel.setDescription("Notifikasi komentar dan balasan pertanyaan follow-up");

            NotificationChannel statusChannel = new NotificationChannel(
                    CHANNEL_STATUS,
                    "Update Status Laporan",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            statusChannel.setDescription("Notifikasi perubahan status laporan pengaduan");

            manager.createNotificationChannel(complaintsChannel);
            manager.createNotificationChannel(commentsChannel);
            manager.createNotificationChannel(statusChannel);
        }
    }

    public static void showNewComplaintNotification(Context context, String reportId, String category, String reporterName) {
        User user = AuthHelper.get().getCurrentUser();
        if (user != null && !user.isTechnician()) {
            // Do not show notification on reporter side when report is submitted
            return;
        }

        String title = "Pengaduan Baru: " + category;
        String body = reporterName + " telah mengirimkan laporan baru.";
        showNotification(context, CHANNEL_COMPLAINTS, (int) System.currentTimeMillis(), title, body, reportId);
    }

    public static void showCommentNotification(Context context, String reportId, String senderName, String message, boolean isReply) {
        User user = AuthHelper.get().getCurrentUser();
        boolean isSenderTechnician = user != null && user.isTechnician();
        showCommentNotification(context, reportId, senderName, isSenderTechnician, message, isReply);
    }

    public static void showCommentNotification(Context context, String reportId, String senderName, boolean isSenderTechnician, String message, boolean isReply) {
        User user = AuthHelper.get().getCurrentUser();
        boolean isCurrentUserTechnician = user != null && user.isTechnician();

        // If reporter posted a follow-up comment (not a reply and not from technician), don't show on reporter side
        if (!isCurrentUserTechnician && !isSenderTechnician && !isReply) {
            return;
        }

        String title;
        if (isSenderTechnician) {
            title = isReply ? "Balasan Komentar dari Teknisi (" + senderName + ")" : "Pesan Teknisi: " + senderName;
        } else {
            title = isReply ? "Balasan Komentar dari " + senderName : "Pesan Follow-up dari " + senderName;
        }
        showNotification(context, CHANNEL_COMMENTS, (int) System.currentTimeMillis(), title, message, reportId);
    }

    public static void showStatusNotification(Context context, String reportId, String category, String statusText) {
        String title = "Update Status: " + category;
        String body = "Status laporan telah diperbarui menjadi: " + statusText;
        showNotification(context, CHANNEL_STATUS, (int) System.currentTimeMillis(), title, body, reportId);
    }

    @SuppressWarnings("MissingPermission")
    private static void showNotification(Context context, String channelId, int notificationId, String title, String body, String reportId) {
        createNotificationChannels(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        Intent intent = new Intent(context, ReportDetailActivity.class);
        if (reportId != null) {
            intent.putExtra(Constants.EXTRA_REPORT_ID, reportId);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.spotfix_logo)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        try {
            manager.notify(notificationId, builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
