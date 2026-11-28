package com.jobmap.server.web;

import com.jobmap.server.model.*;
import com.jobmap.server.repo.*;
import com.jobmap.server.util.FileStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/applicants")
public class ApplicantController {

    private final ApplicantRepository applicants;
    private final JobRepository jobs;
    private final FileStore files;

    public ApplicantController(ApplicantRepository applicants, JobRepository jobs, FileStore files) {
        this.applicants = applicants;
        this.jobs = jobs;
        this.files = files;
    }

    private Applicant find(long id) {
        Applicant a = applicants.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ " + id));
        jobs.findById(a.jobId).ifPresent(j -> a.jobTitle = j.title);
        return a;
    }

    /** GET /api/applicants?ownerId=&jobId=&status=&keyword= */
    @GetMapping
    public List<Applicant> list(@RequestParam String ownerId,
                                @RequestParam(defaultValue = "0") long jobId,
                                @RequestParam(defaultValue = "") String status,
                                @RequestParam(defaultValue = "") String keyword) {
        List<Applicant> list = applicants.search(ownerId, jobId, status, keyword.trim());
        for (Applicant a : list) jobs.findById(a.jobId).ifPresent(j -> a.jobTitle = j.title);
        return list;
    }

    /** GET /api/applicants/mine?candidateId=  -> các hồ sơ một người tìm việc đã nộp, kèm trạng thái hiện tại. */
    @GetMapping("/mine")
    public List<Applicant> mine(@RequestParam String candidateId) {
        List<Applicant> list = applicants.findByCandidateIdOrderByAppliedAtDesc(candidateId);
        for (Applicant a : list) jobs.findById(a.jobId).ifPresent(j -> a.jobTitle = j.title);
        return list;
    }

    @GetMapping("/{id}")
    public Applicant get(@PathVariable long id) {
        return find(id);
    }

    /** Người tìm việc nộp hồ sơ. Sau đó gọi POST /{id}/cv để đính kèm CV. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Applicant submit(@RequestBody Applicant body) {
        Job job = jobs.findById(body.jobId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tin tuyển dụng không tồn tại"));
        if (!Job.OPEN.equals(job.status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tin đã đóng, không nhận hồ sơ");
        body.id = null;
        body.ownerId = job.ownerId;
        body.status = Applicant.NEW;
        body.appliedAt = System.currentTimeMillis();
        body.cvUri = "";
        body.cvFile = "";
        return applicants.save(body);
    }

    /** PUT /api/applicants/{id}/status  body {"status":"APPROVED","interviewTime":"28/10/2026 14:00"} */
    @PutMapping("/{id}/status")
    public Applicant changeStatus(@PathVariable long id, @RequestBody StatusRequest req) {
        Applicant a = find(id);
        if (req.status() == null || !Arrays.asList(Applicant.ALL).contains(req.status()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không hợp lệ");
        a.status = req.status();
        if (req.interviewTime() != null) a.interviewTime = req.interviewTime();
        applicants.save(a);

        if (Applicant.HIRED.equals(a.status)) {   // đủ số lượng thì tự đóng tin
            jobs.findById(a.jobId).ifPresent(j -> {
                if (j.autoClose && Job.OPEN.equals(j.status)
                        && applicants.countByJobIdAndStatus(j.id, Applicant.HIRED) >= j.quantity) {
                    j.status = Job.CLOSED;
                    jobs.save(j);
                }
            });
        }
        return a;
    }

    /** POST /api/applicants/{id}/cv  (multipart, field "file") */
    @PostMapping("/{id}/cv")
    public Applicant uploadCv(@PathVariable long id, @RequestParam("file") MultipartFile file) throws IOException {
        Applicant a = find(id);
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File rỗng");
        a.cvFile = files.store(id, file.getOriginalFilename(), file.getBytes());
        a.cvName = file.getOriginalFilename() == null ? "cv.pdf" : file.getOriginalFilename();
        a.cvUri = "/api/applicants/" + id + "/cv";
        return applicants.save(a);
    }

    /** GET /api/applicants/{id}/cv  (mặc định xem trực tiếp; thêm ?download=1 để tải về) */
    @GetMapping("/{id}/cv")
    public ResponseEntity<Resource> downloadCv(@PathVariable long id,
                                               @RequestParam(defaultValue = "0") int download) throws IOException {
        Applicant a = find(id);
        if (a.cvFile == null || a.cvFile.isEmpty())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ứng viên chưa có CV");
        Path path = files.resolve(a.cvFile);
        if (!Files.exists(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không thấy file CV");

        String type = Files.probeContentType(path);
        String name = a.cvName.isEmpty() ? "cv.pdf" : a.cvName;
        ContentDisposition cd = (download == 1 ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(name, StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.parseMediaType(type != null ? type : "application/pdf"))
                .body(new FileSystemResource(path));
    }
}
