package com.jobmap.application;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.WorkerThread;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

final class CvDocument {
    static final int MAX_BYTES = 10 * 1024 * 1024;

    private CvDocument() { }

    @WorkerThread
    static MultipartBody.Part read(ContentResolver resolver, Uri uri) throws IOException {
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            throw new IOException("Chọn lại CV từ ứng dụng Tệp");
        }
        try {
            String mime = resolver.getType(uri);
            if (!supports(mime)) {
                throw new IOException("Định dạng CV không được hỗ trợ");
            }
            String name;
            try (Cursor cursor = resolver.query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
                if (cursor == null || !cursor.moveToFirst()) {
                    throw new IOException("Không đọc được thông tin CV");
                }
                name = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
                if (name == null || name.trim().isEmpty() || name.matches("(?s).*[\\p{Cntrl}/\\\\].*")) {
                    throw new IOException("Tên CV không hợp lệ");
                }
                int size = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (size >= 0 && !cursor.isNull(size) && cursor.getLong(size) > MAX_BYTES) {
                    throw new IOException("CV vượt quá 10 MB");
                }
            }
            // Không tin dung lượng khai báo của provider. Đọc giới hạn trước khi tạo đơn.
            try (InputStream input = resolver.openInputStream(uri)) {
                if (input == null) {
                    throw new IOException("Không đọc được CV");
                }
                byte[] content = readBounded(input, MAX_BYTES);
                return MultipartBody.Part.createFormData("file", name,
                        RequestBody.create(content, MediaType.get(mime)));
            }
        } catch (SecurityException | IllegalArgumentException denied) {
            throw new IOException("Ứng dụng không đọc được CV. Hãy chọn lại tệp", denied);
        }
    }

    static boolean supports(String mime) {
        return "application/pdf".equals(mime)
                || "application/msword".equals(mime)
                || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(mime);
    }

    static byte[] readBounded(InputStream input, int maxBytes) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (count > maxBytes - output.size()) {
                throw new IOException("CV vượt quá 10 MB");
            }
            output.write(buffer, 0, count);
        }
        if (output.size() == 0) {
            throw new IOException("Tệp CV rỗng");
        }
        return output.toByteArray();
    }
}
