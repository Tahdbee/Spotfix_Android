package com.mobappdev.spotfix.data;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.mobappdev.spotfix.R;
import com.mobappdev.spotfix.models.Report;
import com.mobappdev.spotfix.models.User;
import com.mobappdev.spotfix.utils.Constants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportHelper {

    private static ReportHelper instance;
    private final CollectionReference complaints =
            FirebaseFirestore.getInstance().collection(Constants.COLLECTION_COMPLAINTS);

    public static synchronized ReportHelper get() {
        if (instance == null) {
            instance = new ReportHelper();
        }
        return instance;
    }

    private ReportHelper() {
    }


    public void getMyReports(DataCallback<List<Report>> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        complaints.whereEqualTo("reporterId", user.getUid()).get()
                .addOnSuccessListener(snapshot -> {
                    List<Report> list = toReports(snapshot);
                    sortNewestFirst(list);
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onError(R.string.error_generic));
    }

    public void getAllReports(DataCallback<List<Report>> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null || !user.isTechnician()) {
            callback.onError(R.string.error_not_allowed);
            return;
        }
        complaints.get()
                .addOnSuccessListener(snapshot -> {
                    List<Report> list = toReports(snapshot);
                    sortByUrgency(list);
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onError(R.string.error_generic));
    }

    public void getReport(String reportId, DataCallback<Report> callback) {
        if (AuthHelper.get().getCurrentUser() == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        complaints.document(reportId).get()
                .addOnSuccessListener(doc -> {
                    Report report = doc.toObject(Report.class);
                    if (report == null) {
                        callback.onError(R.string.error_report_not_found);
                    } else {
                        callback.onSuccess(report);
                    }
                })
                .addOnFailureListener(e -> callback.onError(R.string.error_report_not_found));
    }

    public void createReport(Report report, DataCallback<Report> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        report.setStatus(Constants.STATUS_SUBMITTED);
        report.setReporterId(user.getUid());
        report.setReporterName(user.getName());
        report.setReporterEmail(user.getEmail());
        report.setCreatedAt(new Date());

        Map<String, Object> data = new HashMap<>();
        data.put("title", report.getTitle());
        data.put("description", report.getDescription());
        data.put("category", report.getCategory());
        data.put("building", report.getBuilding());
        data.put("room", report.getRoom());
        data.put("location", report.getLocation());
        data.put("urgency", report.getUrgency());
        data.put("status", report.getStatus());
        data.put("photoUrl", report.getPhotoUrl());
        data.put("reporterId", report.getReporterId());
        data.put("reporterName", report.getReporterName());
        data.put("reporterEmail", report.getReporterEmail());
        data.put("createdAt", report.getCreatedAt());

        complaints.add(data)
                .addOnSuccessListener(ref -> {
                    report.setId(ref.getId());
                    callback.onSuccess(report);
                })
                .addOnFailureListener(e -> callback.onError(R.string.error_generic));
    }

    public void updateStatus(String reportId, String newStatus, String note, String proofPhotoUrl,
                             DataCallback<Report> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null || !user.isTechnician()) {
            callback.onError(R.string.error_not_allowed);
            return;
        }
        DocumentReference reportRef = complaints.document(reportId);
        FirebaseFirestore.getInstance().runTransaction(transaction -> {
            Report report = transaction.get(reportRef).toObject(Report.class);
            if (report == null) {
                return new StatusUpdateResult(null, R.string.error_report_not_found);
            }
            if (newStatus == null || !newStatus.equals(Constants.nextStatus(report.getStatus()))) {
                return new StatusUpdateResult(null, R.string.error_invalid_status);
            }

            boolean completing = Constants.STATUS_COMPLETED.equals(newStatus);
            Map<String, Object> changes = new HashMap<>();
            changes.put("status", newStatus);
            if (completing) {
                changes.put("technicianNote", note);
                changes.put("proofPhotoUrl", proofPhotoUrl);
            }
            transaction.update(reportRef, changes);

            report.setId(reportId);
            report.setStatus(newStatus);
            if (completing) {
                report.setTechnicianNote(note);
                report.setProofPhotoUrl(proofPhotoUrl);
            }
            return new StatusUpdateResult(report, 0);
        }).addOnSuccessListener(result -> {
            if (result.errorMessageRes != 0) {
                callback.onError(result.errorMessageRes);
            } else {
                callback.onSuccess(result.report);
            }
        }).addOnFailureListener(e -> callback.onError(R.string.error_generic));
    }

    private static final class StatusUpdateResult {
        final Report report;
        final int errorMessageRes;

        StatusUpdateResult(Report report, int errorMessageRes) {
            this.report = report;
            this.errorMessageRes = errorMessageRes;
        }
    }

    private static List<Report> toReports(QuerySnapshot snapshot) {
        List<Report> list = new ArrayList<>();
        for (QueryDocumentSnapshot doc : snapshot) {
            list.add(doc.toObject(Report.class));
        }
        return list;
    }

    public static List<Report> filterByStatus(List<Report> reports, String... statuses) {
        if (statuses == null || statuses.length == 0) {
            return new ArrayList<>(reports);
        }
        List<String> wanted = Arrays.asList(statuses);
        List<Report> result = new ArrayList<>();
        for (Report r : reports) {
            if (wanted.contains(r.getStatus())) {
                result.add(r);
            }
        }
        return result;
    }

    public static int countByStatus(List<Report> reports, String... statuses) {
        return filterByStatus(reports, statuses).size();
    }

    public static void sortNewestFirst(List<Report> reports) {
        Collections.sort(reports, newestFirst());
    }

    public static void sortByUrgency(List<Report> reports) {
        Collections.sort(reports, (a, b) -> {
            int byUrgency = Integer.compare(urgencyRank(b.getUrgency()), urgencyRank(a.getUrgency()));
            return byUrgency != 0 ? byUrgency : newestFirst().compare(a, b);
        });
    }

    private static Comparator<Report> newestFirst() {
        return (a, b) -> {
            long ta = a.getCreatedAt() == null ? 0 : a.getCreatedAt().getTime();
            long tb = b.getCreatedAt() == null ? 0 : b.getCreatedAt().getTime();
            return Long.compare(tb, ta);
        };
    }

    private static int urgencyRank(String urgency) {
        if (Constants.URGENCY_HIGH.equals(urgency)) return 3;
        if (Constants.URGENCY_MEDIUM.equals(urgency)) return 2;
        if (Constants.URGENCY_LOW.equals(urgency)) return 1;
        return 0;
    }
}