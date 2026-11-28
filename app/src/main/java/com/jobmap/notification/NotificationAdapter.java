
package com.jobmap.notification;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jobmap.R;

import java.util.List;

public class NotificationAdapter
        extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    // Danh sách thông báo
    private final List<JobNotification> notificationList;

    // Callback để Fragment cập nhật số thông báo chưa đọc
    public interface OnNotificationReadListener {
        void onNotificationRead();
    }

    private OnNotificationReadListener listener;

    // Hàm khởi tạo Adapter
    public NotificationAdapter(List<JobNotification> notificationList) {
        this.notificationList = notificationList;
    }

    // Gắn sự kiện khi đọc thông báo
    public void setOnNotificationReadListener(
            OnNotificationReadListener listener) {
        this.listener = listener;
    }

    // Tạo giao diện cho từng thông báo
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);

        return new ViewHolder(view);
    }

    // Đưa dữ liệu vào giao diện
    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder, int position) {

        JobNotification notification = notificationList.get(position);

        // Hiển thị thông tin thông báo
        holder.tvTitle.setText(notification.getTitle());
        holder.tvMessage.setText(notification.getMessage());
        holder.tvTime.setText(notification.getTime());

        // Phân biệt thông báo đã đọc và chưa đọc
        if (notification.isRead()) {

            holder.tvUnreadBadge.setVisibility(View.GONE);
            holder.itemView.setAlpha(0.7f);

        } else {

            holder.tvUnreadBadge.setVisibility(View.VISIBLE);
            holder.itemView.setAlpha(1.0f);
        }

        // Nhấn vào thông báo
        holder.itemView.setOnClickListener(v -> {

            // Chỉ xử lý khi thông báo chưa đọc
            if (!notification.isRead()) {

                // Cập nhật trạng thái trong Repository
                NotificationRepository.markAsRead(notification);

                // Cập nhật giao diện thông báo vừa nhấn
                int adapterPosition =
                        holder.getBindingAdapterPosition();

                if (adapterPosition != RecyclerView.NO_POSITION) {
                    notifyItemChanged(adapterPosition);
                }

                // Báo cho Fragment cập nhật số chưa đọc
                if (listener != null) {
                    listener.onNotificationRead();
                }
            }
        });
    }

    // Số lượng thông báo
    @Override
    public int getItemCount() {
        return notificationList.size();
    }

    // Ánh xạ các TextView
    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle;
        TextView tvMessage;
        TextView tvTime;
        TextView tvUnreadBadge;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvTitle = itemView.findViewById(
                    R.id.tvNotificationTitle);

            tvMessage = itemView.findViewById(
                    R.id.tvNotificationMessage);

            tvTime = itemView.findViewById(
                    R.id.tvNotificationTime);

            tvUnreadBadge = itemView.findViewById(
                    R.id.tvUnreadBadge);
        }
    }
}
