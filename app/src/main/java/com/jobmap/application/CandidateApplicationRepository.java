package com.jobmap.application;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.WorkerThread;

import com.jobmap.core.api.ApplicationApi;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.session.SessionManager;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import okhttp3.MultipartBody;
import retrofit2.Response;

/** Dùng sau khi host đã có API xác thực và nguồn CV xác định được chủ sở hữu. */
public final class CandidateApplicationRepository {
    private final Context app;
    private final ApplicationApi api;

    public CandidateApplicationRepository(Context context, ApplicationApi authenticatedApi) {
        app = context.getApplicationContext();
        // Host phải cung cấp client đã xác thực. Không dùng URL mặc định của bản demo.
        api = Objects.requireNonNull(authenticatedApi);
    }

    @WorkerThread
    public List<Applicant> loadMine(String candidateUid) throws IOException {
        requireCurrentCandidate(candidateUid);
        List<Applicant> rows = requireBody(api.mine(candidateUid).execute(), "Không tải được lịch sử");
        requireCurrentCandidate(candidateUid);
        for (Applicant row : rows) {
            if (row == null || !candidateUid.equals(row.candidateId)) {
                throw new IOException("Lịch sử trả về không khớp tài khoản");
            }
        }
        return rows;
    }

    public static String statusLabel(String status) {
        // Dùng bảng nhãn TV3 nhưng không coi trạng thái ngoài hợp đồng là đơn mới.
        for (int index = 0; index < Applicant.ALL.length; index++) {
            if (Applicant.ALL[index].equals(status)) {
                return Applicant.LABELS[index];
            }
        }
        return "Chưa xác định";
    }

    public Submission newSubmission(long jobId, String cvOwnerUid, Uri cvUri) throws IOException {
        requireCurrentCandidate(cvOwnerUid);
        if (jobId <= 0 || cvUri == null) {
            throw new IOException("Thiếu tin tuyển dụng hoặc CV hợp lệ");
        }
        return new Submission(jobId, cvOwnerUid, cvUri);
    }

    /** Giữ cùng đối tượng này giữa lần gửi và lần thử lại tải CV. */
    public final class Submission {
        private final long jobId;
        private final String uid;
        private final Uri cvUri;
        private long applicationId;
        private boolean creationUncertain;
        private Applicant completed;

        private Submission(long jobId, String uid, Uri cvUri) {
            this.jobId = jobId;
            this.uid = uid;
            this.cvUri = cvUri;
        }

        @WorkerThread
        public synchronized Applicant submitOrRetryUpload() throws IOException {
            requireCurrentCandidate(uid);
            if (completed != null) {
                return completed;
            }
            if (creationUncertain) {
                throw new IOException("Chưa xác nhận được đơn đã tạo. Kiểm tra lịch sử trước khi gửi lại");
            }

            MultipartBody.Part file = CvDocument.read(app.getContentResolver(), cvUri);
            requireCurrentCandidate(uid);
            if (applicationId == 0) {
                Applicant request = new Applicant();
                request.jobId = jobId;
                request.candidateId = uid;
                request.name = SessionManager.getName(app);
                request.email = SessionManager.getEmail(app);

                // Nếu phản hồi tạo đơn thất lạc, không tự POST lại vì server có thể đã lưu đơn.
                creationUncertain = true;
                Response<Applicant> response = api.submit(request).execute();
                if (response.code() == 400 || response.code() == 401 || response.code() == 403
                        || response.code() == 404 || response.code() == 422) {
                    creationUncertain = false;
                }
                Applicant created = requireBody(response, "Không tạo được đơn");
                if (created.id <= 0 || created.jobId != jobId || !uid.equals(created.candidateId)) {
                    throw new IOException("Phản hồi tạo đơn không hợp lệ");
                }
                applicationId = created.id;
                creationUncertain = false;
            }

            // Lỗi upload giữ nguyên ID server, lần thử lại chỉ tải CV cho đúng đơn này.
            requireCurrentCandidate(uid);
            Applicant uploaded = requireBody(api.uploadCv(applicationId, file).execute(), "Chưa tải được CV");
            requireCurrentCandidate(uid);
            if (uploaded.id != applicationId || !uid.equals(uploaded.candidateId)
                    || uploaded.cvUri == null || uploaded.cvUri.trim().isEmpty()) {
                throw new IOException("Server chưa xác nhận CV của đơn");
            }
            completed = uploaded;
            return completed;
        }

        public synchronized long getCreatedApplicationId() {
            return applicationId;
        }
    }

    private void requireCurrentCandidate(String uid) throws IOException {
        if (uid == null || uid.isEmpty() || !uid.equals(SessionManager.getUserId(app))
                || !SessionManager.ROLE_CANDIDATE.equals(SessionManager.getRole(app))) {
            throw new IOException("Phiên người tìm việc đã thay đổi. Hãy đăng nhập và chọn lại CV");
        }
    }

    private static <T> T requireBody(Response<T> response, String message) throws IOException {
        if (!response.isSuccessful() || response.body() == null) {
            if (response.errorBody() != null) {
                response.errorBody().close();
            }
            throw new IOException(message + " (HTTP " + response.code() + ")");
        }
        return response.body();
    }
}
