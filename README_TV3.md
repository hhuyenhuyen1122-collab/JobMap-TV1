# JobMap – phần TV3 (core + employer + API + backend)

Gồm 2 thư mục:
- `android-app/`  : copy nội dung `app/src/main/` vào project Android Studio (package `com.jobmap`)
- `backend/`      : máy chủ Spring Boot + MySQL (đặt cạnh `android-app/` trong repo)

## 1. Cấu trúc code (đúng sơ đồ nhóm)
```
com/jobmap/
├── MainActivity.java                 khung điều hướng theo vai trò (EMPLOYER / CANDIDATE), tab là Fragment
├── core/
│   ├── api/    ApiClient, ApiCallback, StatusRequest, JobApi (TV2), ApplicationApi (TV4)
│   ├── model/  Job, Applicant, Company, Review   (khớp JSON của server)
│   ├── session/SessionManager                    (SharedPreferences: uid, vai trò, tên)
│   ├── db/     DatabaseHelper                    (SQLite chung: favorites + cache employer)
│   └── util/   DistanceUtil                      (Haversine)
└── employer/  (TV3)
    CompanyActivity, CompanyEditActivity, CompanyProfileFragment, HomeFragment, MyJobsFragment,
    JobFormActivity, JobDetailActivity, ApplicantListActivity/Fragment, ApplicantDetailActivity,
    EmployerReviewActivity, JobAdapter, ApplicantAdapter, EmployerApi, EmployerRepository, EmployerSync, EmployerSchema
```
Tài nguyên có tiền tố `emp_` (layout/drawable/color/style) để không trùng tên với file của bạn khác;
riêng `res/layout/activity_main.xml` là bản thay thế file mặc định.

## 2. Ghép vào Android Studio
1. Namespace trong `app/build.gradle.kts` phải là `com.jobmap` (xem dòng `namespace = "..."`).
2. Copy `android-app/app/src/main/java/com/jobmap/*` và `res/*` vào project (ghi đè `MainActivity.java`, `activity_main.xml`).
3. Thêm 4 thư viện (file `build_gradle_additions.txt`) rồi Sync.
4. Dán `AndroidManifest_snippet.xml` vào `AndroidManifest.xml`.
5. Chạy: chưa có màn đăng nhập thì app tự dùng tài khoản nhà tuyển dụng mẫu (`SessionManager.DEMO_ROLE`).

## 3. Cách các bạn khác dùng phần của TV3
| Việc | Gọi |
|---|---|
| Sau khi đăng nhập (TV1) | `SessionManager.saveLogin(ctx, uid, SessionManager.ROLE_CANDIDATE hoặc ROLE_EMPLOYER, name, email)` rồi `startActivity(new Intent(this, MainActivity.class))` |
| Đăng xuất | `SessionManager.logout(ctx)` |
| Gọi API (mọi module) | `JobApi api = ApiClient.of(ctx, JobApi.class); api.nearby(lat,lng,5,null).enqueue(new ApiCallback<List<Job>>(){ onSuccess(...){...} onError(msg){...} });` |
| Danh sách việc + lọc (TV2) | `JobApi.search(null, "OPEN", keyword, category, jobType, minSalary)` |
| Gần bạn / bản đồ (TV2) | `JobApi.nearby(lat, lng, radiusKm, keyword)` → mỗi `Job` có `latitude, longitude, distanceKm` |
| Yêu thích (TV2) | `DatabaseHelper.getInstance(ctx).addFavorite(job) / removeFavorite(id) / isFavorite(id) / getFavorites()` |
| Nộp hồ sơ (TV4) | `ApplicationApi.submit(applicant)` (đặt `jobId`, `candidateId` = uid) rồi `uploadCv(id, part)` |
| Việc đã ứng tuyển + trạng thái (TV4) | `ApplicationApi.mine(candidateId)` |
| Thông báo khi nhà tuyển dụng đổi trạng thái (TV4) | `EmployerRepository.setStatusListener((applicant, oldS, newS) -> { /* ghi Firebase Realtime DB */ });` |
| Thêm bảng SQLite của bạn | viết `XxxSchema.create/drop(db)` rồi thêm 1 dòng vào `DatabaseHelper.onCreate/onUpgrade`, tăng `DB_VERSION` |
| Thêm tab của bạn vào thanh dưới | sửa tên lớp Fragment trong mảng `CANDIDATE_TABS` của `MainActivity` (lớp chưa có thì hiện "Chưa có module") |

Gốc bản đồ: lớp `Job` có `latitude/longitude`; có thể tự tính khoảng cách phía app bằng `DistanceUtil.haversineKm(...)`.

## 4. Backend (thư mục `backend/`)
Yêu cầu: JDK 17, Maven, Docker (hoặc MySQL 8 có sẵn; sửa user/mật khẩu trong `application.properties`).
```bash
cd backend
docker compose up -d
mvn spring-boot:run
```
Lần đầu tự tạo bảng + nạp 50 việc mẫu (TP.HCM, Hà Nội, Đà Nẵng, Cần Thơ), 8 công ty, hồ sơ ứng viên đủ 5 trạng thái, file CV PDF mẫu.
Kiểm tra: `http://localhost:8080/api/jobs/nearby?lat=10.7769&lng=106.7009&radiusKm=5`

| Method | Đường dẫn | Việc |
|---|---|---|
| GET | `/api/jobs?ownerId=&status=&keyword=&category=&jobType=&minSalary=` | danh sách tin (có bộ lọc) |
| GET | `/api/jobs/nearby?lat=&lng=&radiusKm=&keyword=` | việc đang tuyển quanh một điểm, có `distanceKm` |
| GET/POST/PUT/DELETE | `/api/jobs`, `/api/jobs/{id}` | CRUD tin; `PUT /{id}/status`, `POST /{id}/views` |
| GET | `/api/applicants?ownerId=&jobId=&status=&keyword=` | ứng viên của nhà tuyển dụng |
| GET | `/api/applicants/mine?candidateId=` | hồ sơ một người tìm việc đã nộp |
| POST | `/api/applicants` | nộp hồ sơ |
| PUT | `/api/applicants/{id}/status` | đổi trạng thái NEW / APPROVED / INTERVIEW / HIRED / REJECTED |
| POST / GET | `/api/applicants/{id}/cv` | tải CV lên (multipart `file`) / xem hoặc tải (`?download=1`) |
| GET / PUT | `/api/companies/{ownerId}` | hồ sơ công ty |
| GET / POST | `/api/reviews?applicantId=&ownerId=` | nhà tuyển dụng đánh giá ứng viên |

Kết nối: emulator dùng sẵn `http://10.0.2.2:8080/`. Điện thoại thật cùng Wi-Fi: `ApiClient.setBaseUrl(ctx, "http://192.168.x.x:8080/")`.
Chạy offline: `ApiClient.ENABLED = false;`. Tắt dữ liệu mẫu trong máy: `EmployerSchema.SEED_DEMO_DATA = false`.

## 5. Cách module Employer đồng bộ
SQLite là bộ nhớ đệm, server là nguồn chính. Mở tab thì kéo dữ liệu (tối đa 15 giây một lần, `EmployerSync.refresh`);
đổi trạng thái, tạo/sửa/xóa/đóng tin, sửa công ty được đẩy lên server. Thao tác ghi lúc mất mạng chưa được đẩy lên và sẽ bị ghi đè ở lần kéo kế tiếp.

## 6. Chưa kiểm chứng
Chưa build/chạy thật (không có Android SDK, Maven, MySQL trong môi trường soạn code). Đã kiểm tra: cú pháp Java,
XML hợp lệ, mọi `R.id/layout/drawable/color` khớp, khai báo package khớp thư mục, file PDF mẫu mở được, công thức Haversine đúng.
