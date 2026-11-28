package com.jobmap.application;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;

import com.jobmap.core.api.ApplicationApi;
import com.jobmap.core.model.Applicant;
import com.jobmap.core.session.SessionManager;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 29)
public class CandidateApplicationInstrumentedTest {
    @Test
    public void validatesContentUriAndRetriesCvOnSameServerId() throws Exception {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, "JobMap-test-" + UUID.randomUUID() + ".pdf");
        values.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
        Uri document = app.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        assertNotNull(document);
        RecordingApi api = new RecordingApi();
        try {
            try (OutputStream output = app.getContentResolver().openOutputStream(document)) {
                output.write("%PDF-1.4\n".getBytes(StandardCharsets.UTF_8));
            }
            // Phiên và nội dung đều chỉ tồn tại trong bài test. API thay thế không truy cập mạng.
            SessionManager.saveLogin(app, "unit-candidate", SessionManager.ROLE_CANDIDATE, "Test", "");
            CandidateApplicationRepository repository = new CandidateApplicationRepository(app, api);
            CandidateApplicationRepository.Submission submission = repository.newSubmission(9, "unit-candidate", document);
            try {
                submission.submitOrRetryUpload();
                fail("Upload should fail once");
            } catch (IOException expected) {
                assertEquals(7, submission.getCreatedApplicationId());
            }
            assertEquals("/api/applicants/7/cv", submission.submitOrRetryUpload().cvUri);
            submission.submitOrRetryUpload();
            assertEquals(1, api.submits);
            assertEquals(2, api.uploads);
            assertEquals(1, repository.loadMine("unit-candidate").size());

            SessionManager.saveLogin(app, "other-candidate", SessionManager.ROLE_CANDIDATE, "Other", "");
            try {
                submission.submitOrRetryUpload();
                fail("Previous account submission must no longer be usable");
            } catch (IOException expected) {
                assertEquals(2, api.uploads);
            }
        } finally {
            SessionManager.logout(app);
            app.getContentResolver().delete(document, null, null);
        }
    }

    private static final class RecordingApi implements ApplicationApi {
        private int submits;
        private int uploads;
        private Applicant applicant;

        @Override public Call<Applicant> submit(Applicant applicant) {
            submits++;
            assertEquals(9, applicant.jobId);
            assertEquals("unit-candidate", applicant.candidateId);
            applicant.id = 7;
            this.applicant = applicant;
            return returning(Response.success(applicant));
        }

        @Override public Call<Applicant> uploadCv(long id, MultipartBody.Part file) {
            uploads++;
            assertEquals(7, id);
            assertEquals("application/pdf", file.body().contentType().toString());
            if (uploads == 1) {
                return returning(Response.error(503, ResponseBody.create(new byte[0], null)));
            }
            applicant.cvUri = "/api/applicants/7/cv";
            return returning(Response.success(applicant));
        }

        @Override public Call<List<Applicant>> mine(String candidateId) {
            assertEquals("unit-candidate", candidateId);
            return returning(Response.success(Collections.singletonList(applicant)));
        }

        @Override public Call<Applicant> detail(long id) {
            throw new AssertionError("Unexpected API call");
        }

        @SuppressWarnings("unchecked")
        private static <T> Call<T> returning(Response<T> response) {
            return (Call<T>) Proxy.newProxyInstance(Call.class.getClassLoader(), new Class<?>[]{Call.class},
                    (proxy, method, args) -> {
                        if ("execute".equals(method.getName())) {
                            return response;
                        }
                        throw new AssertionError(method.getName());
                    });
        }
    }
}
