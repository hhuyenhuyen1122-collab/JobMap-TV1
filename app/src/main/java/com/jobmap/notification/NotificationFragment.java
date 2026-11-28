
package com.jobmap.notification;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jobmap.R;

import java.util.List;

public class NotificationFragment extends Fragment {

    private TextView tvUnreadCount;
    private Button btnMarkAllRead;
    private RecyclerView rvNotifications;
    private NotificationAdapter adapter;

    // Danh sách thông báo đang hiển thị
    private List<JobNotification> notificationList;

    // Handler giúp cập nhật giao diện trên luồng chính
    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    // Listener nhận sự kiện khi có thông báo mới
    private final NotificationRepository.OnNotificationChangedListener
            notificationListener = () -> {

        // Chuyển việc cập nhật giao diện về luồng chính
        mainHandler.post(() -> {

            // Chỉ cập nhật khi giao diện đang hoạt động
            if (getView() != null && isResumed()) {
                refreshNotifications();
            }
        });
    };

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        // Gắn giao diện XML vào Fragment
        return inflater.inflate(
                R.layout.fragment_notification,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ các thành phần giao diện
        tvUnreadCount =
                view.findViewById(R.id.tvUnreadCount);

        btnMarkAllRead =
                view.findViewById(R.id.btnMarkAllRead);

        rvNotifications =
                view.findViewById(R.id.rvNotifications);

        // Lấy danh sách thông báo từ Repository
        notificationList =
                NotificationRepository.getNotifications();

        // Cấu hình RecyclerView hiển thị danh sách dọc
        rvNotifications.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        // Tạo Adapter
        adapter = new NotificationAdapter(notificationList);

        // Khi người dùng đọc một thông báo
        adapter.setOnNotificationReadListener(() -> {
            updateUnreadCount();
        });

        // Gắn Adapter vào RecyclerView
        rvNotifications.setAdapter(adapter);

        // Hiển thị số thông báo chưa đọc ban đầu
        updateUnreadCount();

        // Xử lý nút đánh dấu tất cả đã đọc
        btnMarkAllRead.setOnClickListener(v -> {

            // Cập nhật dữ liệu trong Repository
            NotificationRepository.markAllAsRead();

            // Làm mới danh sách và số thông báo chưa đọc
            refreshNotifications();
        });
    }

    // ==========================================
    // PHẦN MỚI: LÀM MỚI DANH SÁCH THÔNG BÁO
    // ==========================================

    private void refreshNotifications() {

        if (notificationList == null || adapter == null) {
            return;
        }

        // Xóa dữ liệu cũ trong danh sách hiển thị
        notificationList.clear();

        // Lấy dữ liệu mới nhất từ Repository
        notificationList.addAll(
                NotificationRepository.getNotifications()
        );

        // Cập nhật RecyclerView
        adapter.notifyDataSetChanged();

        // Cập nhật số thông báo chưa đọc
        updateUnreadCount();
    }

    // Cập nhật số thông báo chưa đọc
    private void updateUnreadCount() {

        int unreadCount =
                NotificationRepository.getUnreadCount();

        tvUnreadCount.setText(
                "Bạn có " + unreadCount
                        + " thông báo chưa đọc"
        );

        // Vô hiệu hóa nút nếu đã đọc tất cả
        btnMarkAllRead.setEnabled(unreadCount > 0);
    }

    // ==========================================
    // PHẦN MỚI: ĐĂNG KÝ THEO DÕI THÔNG BÁO
    // ==========================================

    @Override
    public void onResume() {
        super.onResume();

        // Đăng ký lắng nghe thông báo mới
        NotificationRepository.addListener(
                notificationListener
        );

        // Cập nhật dữ liệu khi quay lại màn hình
        refreshNotifications();
    }

    @Override
    public void onPause() {

        // Hủy đăng ký khi rời khỏi màn hình
        NotificationRepository.removeListener(
                notificationListener
        );

        // Hủy các tác vụ cập nhật giao diện đang chờ
        mainHandler.removeCallbacksAndMessages(null);

        super.onPause();
    }

    @Override
    public void onDestroyView() {

        // Giải phóng các tham chiếu giao diện
        rvNotifications.setAdapter(null);

        adapter = null;
        notificationList = null;
        rvNotifications = null;
        tvUnreadCount = null;
        btnMarkAllRead = null;

        super.onDestroyView();
    }
}
