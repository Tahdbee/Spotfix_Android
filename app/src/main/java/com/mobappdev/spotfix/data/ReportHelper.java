package com.mobappdev.spotfix.data;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.mobappdev.spotfix.R;
import com.mobappdev.spotfix.models.Comment;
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
                }).addOnFailureListener(e -> {
        android.util.Log.e("SpotFix", "updateReport failed", e);
        callback.onError(R.string.error_generic);
    });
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
        complaints.document(reportId).get(com.google.firebase.firestore.Source.SERVER)
                .addOnSuccessListener(doc -> {
                    Report report = doc.toObject(Report.class);
                    if (report == null) {
                        callback.onError(R.string.error_report_not_found);
                    } else {
                        callback.onSuccess(report);
                    }
                })
                .addOnFailureListener(e -> complaints.document(reportId).get(com.google.firebase.firestore.Source.CACHE)
                        .addOnSuccessListener(doc -> {
                            Report report = doc.toObject(Report.class);
                            if (report == null) {
                                callback.onError(R.string.error_report_not_found);
                            } else {
                                callback.onSuccess(report);
                            }
                        })
                        .addOnFailureListener(e2 -> callback.onError(R.string.error_report_not_found)));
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

    public void updateReport(String reportId, Report edited, DataCallback<Report> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        if (user.isTechnician()) {
            callback.onError(R.string.error_edit_not_allowed);
            return;
        }
        DocumentReference reportRef = complaints.document(reportId);
        reportRef.get().addOnSuccessListener(doc -> {
            Report current = doc.toObject(Report.class);
            if (current == null) {
                callback.onError(R.string.error_report_not_found);
                return;
            }
            boolean isOwner = current.getReporterId() == null || (user.getUid() != null && user.getUid().equals(current.getReporterId()));
            if (!isOwner || !Constants.STATUS_SUBMITTED.equals(current.getStatus())) {
                callback.onError(R.string.error_edit_not_allowed);
                return;
            }

            Map<String, Object> changes = new HashMap<>();
            if (edited.getTitle() != null) changes.put("title", edited.getTitle());
            if (edited.getDescription() != null) changes.put("description", edited.getDescription());
            if (edited.getCategory() != null) changes.put("category", edited.getCategory());
            if (edited.getBuilding() != null) changes.put("building", edited.getBuilding());
            if (edited.getRoom() != null) changes.put("room", edited.getRoom());
            if (edited.getLocation() != null) changes.put("location", edited.getLocation());
            if (edited.getUrgency() != null) changes.put("urgency", edited.getUrgency());
            if (edited.getPhotoUrl() != null) changes.put("photoUrl", edited.getPhotoUrl());
            changes.put("updatedAt", new Date());

            reportRef.update(changes)
                    .addOnSuccessListener(v -> {
                        current.setId(reportId);
                        if (edited.getTitle() != null) current.setTitle(edited.getTitle());
                        if (edited.getDescription() != null) current.setDescription(edited.getDescription());
                        if (edited.getCategory() != null) current.setCategory(edited.getCategory());
                        if (edited.getBuilding() != null) current.setBuilding(edited.getBuilding());
                        if (edited.getRoom() != null) current.setRoom(edited.getRoom());
                        if (edited.getLocation() != null) current.setLocation(edited.getLocation());
                        if (edited.getUrgency() != null) current.setUrgency(edited.getUrgency());
                        if (edited.getPhotoUrl() != null) current.setPhotoUrl(edited.getPhotoUrl());
                        callback.onSuccess(current);
                    })
                    .addOnFailureListener(e -> {
                        android.util.Log.e("ReportHelper", "updateReport failed", e);
                        callback.onError(R.string.error_generic);
                    });
        }).addOnFailureListener(e -> {
            android.util.Log.e("ReportHelper", "getReport failed", e);
            callback.onError(R.string.error_generic);
        });
    }

    public void deleteReport(String reportId, DataCallback<Void> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        if (user.isTechnician()) {
            callback.onError(R.string.error_delete_not_allowed);
            return;
        }
        DocumentReference reportRef = complaints.document(reportId);
        FirebaseFirestore.getInstance().runTransaction(transaction -> {
            Report current = transaction.get(reportRef).toObject(Report.class);
            if (current == null) {
                return new StatusUpdateResult(null, R.string.error_report_not_found);
            }
            boolean isOwner = current.getReporterId() == null || (user.getUid() != null && user.getUid().equals(current.getReporterId()));
            if (!isOwner
                    || !Constants.STATUS_SUBMITTED.equals(current.getStatus())) {

                return new StatusUpdateResult(null, R.string.error_delete_not_allowed);
            }
            transaction.delete(reportRef);
            return new StatusUpdateResult(current, 0);
        }).addOnSuccessListener(result -> {
            if (result.errorMessageRes != 0) {
                callback.onError(result.errorMessageRes);
            } else {
                callback.onSuccess(null);
            }
        }).addOnFailureListener(e -> {
            android.util.Log.e("SpotFix", "deleteReport failed", e);
            callback.onError(R.string.error_generic);
        });
    }
    public void updateStatus(String reportId, String newStatus, String note, String proofPhotoUrl,
                             DataCallback<Report> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null || !user.isTechnician()) {
            callback.onError(R.string.error_not_allowed);
            return;
        }
        DocumentReference reportRef = complaints.document(reportId);
        reportRef.get().addOnSuccessListener(doc -> {
            Report report = doc.toObject(Report.class);
            if (report == null) {
                callback.onError(R.string.error_report_not_found);
                return;
            }
            if (newStatus == null || !newStatus.equals(Constants.nextStatus(report.getStatus()))) {
                callback.onError(R.string.error_invalid_status);
                return;
            }

            boolean completing = Constants.STATUS_COMPLETED.equals(newStatus);
            Map<String, Object> changes = new HashMap<>();
            changes.put("status", newStatus);
            if (completing) {
                if (note != null) changes.put("technicianNote", note);
                if (proofPhotoUrl != null) changes.put("proofPhotoUrl", proofPhotoUrl);
            }

            reportRef.update(changes)
                    .addOnSuccessListener(v -> {
                        report.setId(reportId);
                        report.setStatus(newStatus);
                        if (completing) {
                            report.setTechnicianNote(note);
                            report.setProofPhotoUrl(proofPhotoUrl);
                        }
                        callback.onSuccess(report);
                    })
                    .addOnFailureListener(e -> callback.onError(R.string.error_generic));
        }).addOnFailureListener(e -> callback.onError(R.string.error_generic));
    }

    public void addComment(String reportId, Comment comment, DataCallback<Comment> callback) {
        User user = AuthHelper.get().getCurrentUser();
        if (user == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        comment.setReportId(reportId);
        comment.setUserId(user.getUid());
        comment.setUserName(user.getName());
        comment.setUserRole(user.getRole());
        comment.setCreatedAt(new Date());

        Map<String, Object> data = new HashMap<>();
        data.put("reportId", comment.getReportId());
        data.put("userId", comment.getUserId());
        data.put("userName", comment.getUserName());
        data.put("userRole", comment.getUserRole());
        data.put("text", comment.getText());
        data.put("createdAt", comment.getCreatedAt());
        data.put("parentCommentId", comment.getParentCommentId());
        data.put("parentUserName", comment.getParentUserName());

        complaints.document(reportId).collection("comments").add(data)
                .addOnSuccessListener(ref -> {
                    comment.setId(ref.getId());
                    callback.onSuccess(comment);
                })
                .addOnFailureListener(e -> {
                    android.util.Log.e("ReportHelper", "addComment failed", e);
                    callback.onError(R.string.error_generic);
                });
    }

    public void getComments(String reportId, DataCallback<List<Comment>> callback) {
        if (AuthHelper.get().getCurrentUser() == null) {
            callback.onError(R.string.error_not_logged_in);
            return;
        }
        complaints.document(reportId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<Comment> list = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshot) {
                        Comment c = doc.toObject(Comment.class);
                        c.setId(doc.getId());
                        list.add(c);
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> complaints.document(reportId).collection("comments").get()
                        .addOnSuccessListener(snapshot -> {
                            List<Comment> list = new ArrayList<>();
                            for (QueryDocumentSnapshot doc : snapshot) {
                                Comment c = doc.toObject(Comment.class);
                                c.setId(doc.getId());
                                list.add(c);
                            }
                            Collections.sort(list, (a, b) -> {
                                long ta = a.getCreatedAt() == null ? 0 : a.getCreatedAt().getTime();
                                long tb = b.getCreatedAt() == null ? 0 : b.getCreatedAt().getTime();
                                return Long.compare(ta, tb);
                            });
                            callback.onSuccess(list);
                        })
                        .addOnFailureListener(e2 -> callback.onError(R.string.error_generic)));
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

    private static class StatusUpdateResult {
        final Report report;
        final int errorMessageRes;

        StatusUpdateResult(Report report, int errorMessageRes) {
            this.report = report;
            this.errorMessageRes = errorMessageRes;
        }
    }
}
