package com.mobappdev.spotfix.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.mobappdev.spotfix.R;
import com.mobappdev.spotfix.models.Comment;
import com.mobappdev.spotfix.utils.Constants;
import com.mobappdev.spotfix.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {

    public interface OnReplyClickListener {
        void onReplyClick(Comment comment);
    }

    private final List<Comment> items = new ArrayList<>();
    private final OnReplyClickListener replyClickListener;

    public CommentAdapter(OnReplyClickListener replyClickListener) {
        this.replyClickListener = replyClickListener;
    }

    public void submitList(List<Comment> comments) {
        items.clear();
        if (comments != null) {
            items.addAll(comments);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Comment comment = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvAvatar.setText(UiUtils.initials(comment.getUserName()));
        holder.tvUserName.setText(comment.getUserName());
        holder.tvTime.setText(UiUtils.timeAgo(comment.getCreatedAt()));
        holder.tvText.setText(comment.getText());

        boolean isTech = Constants.ROLE_TECHNICIAN.equals(comment.getUserRole());
        holder.tvRoleBadge.setText(UiUtils.roleLabel(context, comment.getUserRole()));
        holder.tvRoleBadge.setBackgroundResource(isTech ? R.drawable.bg_pill_in_progress : R.drawable.bg_pill_submitted);
        holder.tvRoleBadge.setTextColor(ContextCompat.getColor(context, isTech ? R.color.pill_in_progress_text : R.color.pill_submitted_text));

        if (comment.getParentCommentId() != null && comment.getParentUserName() != null) {
            holder.tvReplyTarget.setVisibility(View.VISIBLE);
            holder.tvReplyTarget.setText(context.getString(R.string.replying_to, comment.getParentUserName()));
            holder.card.setStrokeColor(ContextCompat.getColor(context, R.color.ocean_cobalt));
            holder.card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.alabaster_ice));
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.card.getLayoutParams();
            params.leftMargin = context.getResources().getDimensionPixelSize(R.dimen.space_xl);
            holder.card.setLayoutParams(params);
        } else {
            holder.tvReplyTarget.setVisibility(View.GONE);
            holder.card.setStrokeColor(ContextCompat.getColor(context, R.color.hairline));
            holder.card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.surface_white));
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) holder.card.getLayoutParams();
            params.leftMargin = 0;
            holder.card.setLayoutParams(params);
        }

        holder.btnReply.setOnClickListener(v -> {
            if (replyClickListener != null) {
                replyClickListener.onReplyClick(comment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView tvAvatar;
        final TextView tvUserName;
        final TextView tvRoleBadge;
        final TextView tvReplyTarget;
        final TextView tvTime;
        final TextView tvText;
        final TextView btnReply;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.card_comment);
            tvAvatar = itemView.findViewById(R.id.tv_comment_avatar);
            tvUserName = itemView.findViewById(R.id.tv_comment_user_name);
            tvRoleBadge = itemView.findViewById(R.id.tv_comment_role_badge);
            tvReplyTarget = itemView.findViewById(R.id.tv_comment_reply_target);
            tvTime = itemView.findViewById(R.id.tv_comment_time);
            tvText = itemView.findViewById(R.id.tv_comment_text);
            btnReply = itemView.findViewById(R.id.btn_reply_comment);
        }
    }
}
