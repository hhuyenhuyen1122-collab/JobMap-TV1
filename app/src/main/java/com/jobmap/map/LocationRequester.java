package com.jobmap.map;

import android.Manifest;
import android.content.Context;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

/**
 * Xin quyền vị trí lúc chạy rồi lấy vị trí hiện tại.
 * Tạo đối tượng này trong onCreate của Activity/Fragment (trước khi màn hình ở trạng thái STARTED).
 * Từ chối quyền thì trả về vị trí mặc định (Quận 1), ứng dụng không dừng.
 */
public class LocationRequester {
    private final Context context;
    private final ActivityResultLauncher<String> launcher;
    private LocationHelper.Listener pending;

    public LocationRequester(ActivityResultCaller caller, Context context) {
        this.context = context.getApplicationContext();
        this.launcher = caller.registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                new ActivityResultCallback<Boolean>() {
                    @Override
                    public void onActivityResult(Boolean granted) {
                        LocationHelper.Listener l = pending;
                        pending = null;
                        if (l != null) LocationHelper.fetch(LocationRequester.this.context, l);
                    }
                });
    }

    public void request(LocationHelper.Listener listener) {
        if (LocationHelper.hasPermission(context)) {
            LocationHelper.fetch(context, listener);
        } else {
            pending = listener;
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }
}
