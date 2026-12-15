package com.mobappdev.spotfix.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mobappdev.spotfix.R;
import com.mobappdev.spotfix.adapters.CommentAdapter;
import com.mobappdev.spotfix.data.AuthHelper;
import com.mobappdev.spotfix.data.DataCallback;
import com.mobappdev.spotfix.data.PhotoHelper;
import com.mobappdev.spotfix.data.ReportHelper;
import com.mobappdev.spotfix.models.Comment;
import com.mobappdev.spotfix.models.Report;
import com.mobappdev.spotfix.models.User;
import com.mobappdev.spotfix.utils.Constants;
import com.mobappdev.spotfix.utils.NavHelper;
import com.mobappdev.spotfix.utils.NotificationHelper;
import com.mobappdev.spotfix.utils.UiUtils;

import java.util.List;

public class ReportDetailActivity extends AppCompatActivity {

    private String reportId;
    private boolean isTechnician;

    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvId;
    private TextView tvStatus;
    private TextView tvDescription;
    private ImageView ivPhoto;
    private View cardTechnician;
    private TextView tvTechnicianNote;
    private ImageView ivProofPhoto;
    private MaterialButton btnStartRepair;
    private MaterialButton btnMarkCompleted;
    private MaterialButton btnEditReport;
    private MaterialButton btnDeleteReport;
    private User currentUser;
    private View[] stepDots;
    private View[] stepLines;

    private View cardDiscussion;
    private RecyclerView rvComments;
    private TextView tvEmptyComments;
    private View layoutReplyIndicator;
    private TextView tvReplyIndicator;
    private View btnCancelReply;
    private EditText etCommentInput;
    private MaterialButton btnSendComment;
    private CommentAdapter commentAdapter;
    private Comment replyToComment;
    private Report currentReport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        User user = AuthHelper.get().getCurrentUser();
        reportId = getIntent().getStringExtra(Constants.EXTRA_REPORT_ID);
        if (user == null) {
            NavHelper.openLogin(this);
            return;
        }
        if (reportId == null) {
            Toast.makeText(this, R.string.error_report_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        isTechnician = user.isTechnician();
        currentUser = user;

        setContentView(R.layout.activity_report_detail);
        UiUtils.setupEdgeToEdge(this, findViewById(R.id.root));
        UiUtils.bindHeader(this, user);

        tvTitle = findViewById(R.id.tv_detail_title);
        tvSubtitle = findViewById(R.id.tv_detail_subtitle);
        tvId = findViewById(R.id.tv_detail_id);
        tvStatus = findViewById(R.id.tv_detail_status);
        tvDescription = findViewById(R.id.tv_detail_description);
        ivPhoto = findViewById(R.id.iv_detail_photo);
        cardTechnician = findViewById(R.id.card_technician);
        tvTechnicianNote = findViewById(R.id.tv_technician_note);
        ivProofPhoto = findViewById(R.id.iv_proof_photo);
        btnStartRepair = findViewById(R.id.btn_start_repair);
        btnMarkCompleted = findViewById(R.id.btn_mark_completed);
        btnEditReport = findViewById(R.id.btn_edit_report);
        btnDeleteReport = findViewById(R.id.btn_delete_report);
        stepDots = new View[]{findViewById(R.id.step_dot_1), findViewById(R.id.step_dot_2), findViewById(R.id.step_dot_3)};
        stepLines = new View[]{findViewById(R.id.step_line_1), findViewById(R.id.step_line_2)};

        cardDiscussion = findViewById(R.id.card_discussion);
        rvComments = findViewById(R.id.rv_comments);
        tvEmptyComments = findViewById(R.id.tv_empty_comments);
        layoutReplyIndicator = findViewById(R.id.layout_reply_indicator);
        tvReplyIndicator = findViewById(R.id.tv_reply_indicator);
        btnCancelReply = findViewById(R.id.btn_cancel_reply);
        etCommentInput = findViewById(R.id.et_comment_input);
        btnSendComment = findViewById(R.id.btn_send_comment);

        if (!isTechnician && cardDiscussion != null) {
            cardDiscussion.setVisibility(View.GONE);
        }

        if (rvComments != null) {
            rvComments.setLayoutManager(new LinearLayoutManager(this));
            commentAdapter = new CommentAdapter(this::onReplyCommentClicked);
            rvComments.setAdapter(commentAdapter);
        }

        if (btnCancelReply != null) {
            btnCancelReply.setOnClickListener(v -> clearReplyState());
        }
        if (btnSendComment != null) {
            btnSendComment.setOnClickListener(v -> sendComment());
        }

        TextView tvBack = findViewById(R.id.tv_back);
        tvBack.setText(isTechnician ? R.string.back_to_reports : R.string.back_to_history);
        tvBack.setOnClickListener(v -> finish());

        TextView tvCardTitle = findViewById(R.id.tv_card_title);
        tvCardTitle.setText(isTechnician ? R.string.card_report : R.string.card_my_report);

        findViewById(R.id.row_reporter).setVisibility(isTechnician ? View.VISIBLE : View.GONE);
        findViewById(R.id.row_contact).setVisibility(isTechnician ? View.VISIBLE : View.GONE);
        View bottomNav = findViewById(R.id.bottom_nav);
        if (isTechnician) {
            bottomNav.setVisibility(View.GONE);
        } else {
            bottomNav.setVisibility(View.VISIBLE);
            NavHelper.setupReporterNav(this, findViewById(R.id.bottom_nav), R.id.nav_history, false);
        }
        btnStartRepair.setVisibility(View.GONE);
        btnMarkCompleted.setVisibility(View.GONE);
        btnEditReport.setVisibility(View.GONE);
        btnDeleteReport.setVisibility(View.GONE);

        btnStartRepair.setOnClickListener(v -> startRepair());
        btnMarkCompleted.setOnClickListener(v -> {
            Intent intent = new Intent(this, CompleteReportActivity.class);
            intent.putExtra(Constants.EXTRA_REPORT_ID, reportId);
            startActivity(intent);
        });
        btnEditReport.setOnClickListener(v -> {
            Intent intent = new Intent(this, NewReportActivity.class);
            intent.putExtra(Constants.EXTRA_REPORT_ID, reportId);
            startActivity(intent);
        });
        btnDeleteReport.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.delete_confirm_title)
                        .setPositiveButton(R.string.btn_yes, (dialog, which) -> deleteReport())
                        .setNegativeButton(R.string.btn_no, null)
                        .show());

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvTitle != null) loadReport();
    }

    private void loadReport() {
        ReportHelper.get().getReport(reportId, new DataCallback<Report>() {
            @Override
            public void onSuccess(Report report) {
                if (isFinishing()) return;
                currentReport = report;
                bind(report);
                loadComments();
            }

            @Override
            public void onError(int messageRes) {
                if (isFinishing()) return;
                Toast.makeText(ReportDetailActivity.this, messageRes, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void loadComments() {
        ReportHelper.get().getComments(reportId, new DataCallback<List<Comment>>() {
            @Override
            public void onSuccess(List<Comment> result) {
                if (isFinishing()) return;
                boolean hasTechComment = false;
                if (result != null) {
                    for (Comment c : result) {
                        if (Constants.ROLE_TECHNICIAN.equals(c.getUserRole())) {
                            hasTechComment = true;
                            break;
                        }
                    }
                }

                if (!isTechnician && !hasTechComment) {
                    if (cardDiscussion != null) cardDiscussion.setVisibility(View.GONE);
                    return;
                }

                if (cardDiscussion != null) cardDiscussion.setVisibility(View.VISIBLE);

                if (result == null || result.isEmpty()) {
                    if (tvEmptyComments != null) tvEmptyComments.setVisibility(View.VISIBLE);
                    if (rvComments != null) rvComments.setVisibility(View.GONE);
                } else {
                    if (tvEmptyComments != null) tvEmptyComments.setVisibility(View.GONE);
                    if (rvComments != null) rvComments.setVisibility(View.VISIBLE);
                    if (commentAdapter != null) commentAdapter.submitList(result);
                }
            }

            @Override
            public void onError(int messageRes) {
                if (isFinishing()) return;
                if (!isTechnician) {
                    if (cardDiscussion != null) cardDiscussion.setVisibility(View.GONE);
                } else {
                    if (cardDiscussion != null) cardDiscussion.setVisibility(View.VISIBLE);
                    if (tvEmptyComments != null) tvEmptyComments.setVisibility(View.VISIBLE);
                    if (rvComments != null) rvComments.setVisibility(View.GONE);
                }
            }
        });
    }

    private void onReplyCommentClicked(Comment comment) {
        replyToComment = comment;
        if (layoutReplyIndicator != null) layoutReplyIndicator.setVisibility(View.VISIBLE);
        if (tvReplyIndicator != null) {
            tvReplyIndicator.setText(getString(R.string.replying_to, comment.getUserName()));
        }
        if (etCommentInput != null) {
            etCommentInput.requestFocus();
        }
    }

    private void clearReplyState() {
        replyToComment = null;
        if (layoutReplyIndicator != null) layoutReplyIndicator.setVisibility(View.GONE);
        if (tvReplyIndicator != null) tvReplyIndicator.setText("");
    }

    private void sendComment() {
        if (etCommentInput == null) return;
        String text = etCommentInput.getText() != null ? etCommentInput.getText().toString().trim() : "";
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.error_comment_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        UiUtils.setLoading(btnSendComment, true, R.string.btn_send_comment);
        Comment comment = new Comment();
        comment.setText(text);
        if (replyToComment != null) {
            comment.setParentCommentId(replyToComment.getId());
            comment.setParentUserName(replyToComment.getUserName());
        }

        ReportHelper.get().addComment(reportId, comment, new DataCallback<Comment>() {
            @Override
            public void onSuccess(Comment newComment) {
                if (isFinishing()) return;
                UiUtils.setLoading(btnSendComment, false, R.string.btn_send_comment);
                etCommentInput.setText("");
                boolean isReply = replyToComment != null;
                clearReplyState();
                Toast.makeText(ReportDetailActivity.this, R.string.comment_posted, Toast.LENGTH_SHORT).show();
                loadComments();

                NotificationHelper.showCommentNotification(
                        ReportDetailActivity.this,
                        reportId,
                        currentUser.getName(),
                        text,
                        isReply
                );
            }

            @Override
            public void onError(int messageRes) {
                if (isFinishing()) return;
                UiUtils.setLoading(btnSendComment, false, R.string.btn_send_comment);
                Toast.makeText(ReportDetailActivity.this, messageRes, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bind(Report report) {
        tvTitle.setText(report.getCategory());
        tvSubtitle.setText(report.getLocation());
        tvId.setText(UiUtils.reportLabel(this, report.getId()));
        UiUtils.bindStatus(tvStatus, report.getStatus());
        bindStepper(report.getStatus());

        UiUtils.bindInfoRow(findViewById(R.id.row_urgency), R.string.label_urgency,
                UiUtils.urgencyLabel(this, report.getUrgency()));
        UiUtils.bindInfoRow(findViewById(R.id.row_reported), R.string.label_reported,
                UiUtils.formatDate(report.getCreatedAt()));
        UiUtils.bindInfoRow(findViewById(R.id.row_reporter), R.string.label_reporter, report.getReporterName());
        UiUtils.bindInfoRow(findViewById(R.id.row_contact), R.string.label_contact, report.getReporterEmail());
        tvDescription.setText(report.getDescription());
        PhotoHelper.loadInto(ivPhoto, report.getPhotoUrl());

        boolean completed = Constants.STATUS_COMPLETED.equals(report.getStatus());
        cardTechnician.setVisibility(completed ? View.VISIBLE : View.GONE);
        if (completed) {
            String note = report.getTechnicianNote();
            if (note == null || note.trim().isEmpty()) {
                tvTechnicianNote.setText(R.string.no_note);
            } else {
                tvTechnicianNote.setText(note);
            }
            PhotoHelper.loadInto(ivProofPhoto, report.getProofPhotoUrl());

        }

        boolean canEdit = !isTechnician
                && Constants.STATUS_SUBMITTED.equals(report.getStatus())
                && (report.getReporterId() == null || (currentUser != null && currentUser.getUid() != null && currentUser.getUid().equals(report.getReporterId())));
        btnEditReport.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        btnDeleteReport.setVisibility(canEdit ? View.VISIBLE : View.GONE);

        if (isTechnician) {
            btnStartRepair.setVisibility(Constants.STATUS_SUBMITTED.equals(report.getStatus()) ? View.VISIBLE : View.GONE);
            btnMarkCompleted.setVisibility(Constants.STATUS_IN_PROGRESS.equals(report.getStatus()) ? View.VISIBLE : View.GONE);
        }
    }

    private void bindStepper(String status) {
        int reached = 0;
        if (Constants.STATUS_IN_PROGRESS.equals(status)) reached = 1;
        if (Constants.STATUS_COMPLETED.equals(status)) reached = 2;

        for (int i = 0; i < stepDots.length; i++) {
            stepDots[i].setBackgroundResource(i <= reached ? R.drawable.bg_step_dot_done : R.drawable.bg_step_dot_todo);
        }
        for (int i = 0; i < stepLines.length; i++) {
            stepLines[i].setBackgroundColor(ContextCompat.getColor(this,
                    i + 1 <= reached ? R.color.deep_navy : R.color.hairline));
        }
    }

    private void startRepair() {
        UiUtils.setLoading(btnStartRepair, true, R.string.btn_start_repair);
        ReportHelper.get().updateStatus(reportId, Constants.STATUS_IN_PROGRESS, null, null,
                new DataCallback<Report>() {
                    @Override
                    public void onSuccess(Report report) {
                        if (isFinishing()) return;
                        UiUtils.setLoading(btnStartRepair, false, R.string.btn_start_repair);
                        Toast.makeText(ReportDetailActivity.this, R.string.status_updated, Toast.LENGTH_SHORT).show();
                        bind(report);
                        NotificationHelper.showStatusNotification(
                                ReportDetailActivity.this,
                                reportId,
                                report.getCategory(),
                                UiUtils.statusLabel(ReportDetailActivity.this, Constants.STATUS_IN_PROGRESS)
                        );
                    }

                    @Override
                    public void onError(int messageRes) {
                        if (isFinishing()) return;
                        UiUtils.setLoading(btnStartRepair, false, R.string.btn_start_repair);
                        Toast.makeText(ReportDetailActivity.this, messageRes, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void deleteReport() {
        UiUtils.setLoading(btnDeleteReport, true, R.string.btn_delete_report);
        ReportHelper.get().deleteReport(reportId, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void unused) {
                if (isFinishing()) return;
                Toast.makeText(ReportDetailActivity.this, R.string.report_deleted, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(int messageRes) {
                if (isFinishing()) return;
                UiUtils.setLoading(btnDeleteReport, false, R.string.btn_delete_report);
                Toast.makeText(ReportDetailActivity.this, messageRes, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
