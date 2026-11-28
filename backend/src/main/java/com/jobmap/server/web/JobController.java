package com.jobmap.server.web;

import com.jobmap.server.model.*;
import com.jobmap.server.repo.*;
import com.jobmap.server.util.GeoUtil;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private static final long DAY = 86400000L;

    private final JobRepository jobs;
    private final ApplicantRepository applicants;
    private final ReviewRepository reviews;
    private final CompanyRepository companies;

    public JobController(JobRepository jobs, ApplicantRepository applicants, ReviewRepository reviews,
                         CompanyRepository companies) {
        this.jobs = jobs;
        this.applicants = applicants;
        this.reviews = reviews;
        this.companies = companies;
    }

    private Job fill(Job j) {
        j.applicantCount = (int) applicants.countByJobId(j.id);
        j.newCount = (int) applicants.countByJobIdAndStatus(j.id, Applicant.NEW);
        companies.findByOwnerId(j.ownerId).ifPresent(c ->
                j.companyName = c.shortName.isEmpty() ? c.name : c.shortName);
        return j;
    }

    private Job find(long id) {
        return jobs.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tin " + id));
    }

    /** GET /api/jobs?ownerId=&status=&keyword= */
    @GetMapping
    public List<Job> list(@RequestParam(defaultValue = "") String ownerId,
                          @RequestParam(defaultValue = "") String status,
                          @RequestParam(defaultValue = "") String keyword,
                          @RequestParam(defaultValue = "") String category,
                          @RequestParam(defaultValue = "") String jobType,
                          @RequestParam(defaultValue = "0") int minSalary) {
        jobs.closeExpired(System.currentTimeMillis());
        List<Job> list = new ArrayList<>(jobs.search(ownerId, status, keyword.trim()));
        // bộ lọc cho người tìm việc: ngành, hình thức, lương tối thiểu (triệu VNĐ, tính theo mức cao nhất của tin)
        list.removeIf(j -> (!category.isEmpty() && !category.equals(j.category))
                || (!jobType.isEmpty() && !jobType.equals(j.jobType))
                || (minSalary > 0 && !j.negotiable && j.salaryMax < minSalary));
        list.forEach(this::fill);
        return list;
    }

    /** GET /api/jobs/nearby?lat=&lng=&radiusKm=&keyword=  -> việc đang tuyển trong bán kính, gần nhất trước. */
    @GetMapping("/nearby")
    public List<Job> nearby(@RequestParam double lat, @RequestParam double lng,
                            @RequestParam(defaultValue = "10") double radiusKm,
                            @RequestParam(defaultValue = "") String keyword) {
        jobs.closeExpired(System.currentTimeMillis());
        String kw = keyword.trim().toLowerCase();
        List<Job> result = new ArrayList<>();
        for (Job j : jobs.findByStatus(Job.OPEN)) {
            if (!kw.isEmpty() && !j.title.toLowerCase().contains(kw)
                    && !j.category.toLowerCase().contains(kw)) continue;
            double d = GeoUtil.haversineKm(lat, lng, j.latitude, j.longitude);
            if (d <= radiusKm) {
                j.distanceKm = Math.round(d * 100) / 100.0;
                result.add(fill(j));
            }
        }
        result.sort(Comparator.comparingDouble(j -> j.distanceKm));
        return result;
    }

    @GetMapping("/{id}")
    public Job get(@PathVariable long id) {
        return fill(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Job create(@RequestBody Job body) {
        if (body.title == null || body.title.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu tiêu đề");
        body.id = null;
        if (body.postedAt <= 0) body.postedAt = System.currentTimeMillis();
        Job saved = jobs.save(body);
        if (saved.code == null || saved.code.isEmpty()) {
            saved.code = "TD-" + (1000 + saved.id);
            saved = jobs.save(saved);
        }
        return fill(saved);
    }

    @PutMapping("/{id}")
    public Job update(@PathVariable long id, @RequestBody Job b) {
        Job j = find(id);
        j.title = b.title;
        j.category = b.category;
        j.levels = b.levels;
        j.jobType = b.jobType;
        j.salaryMin = b.salaryMin;
        j.salaryMax = b.salaryMax;
        j.negotiable = b.negotiable;
        j.showSalary = b.showSalary;
        j.address = b.address;
        j.latitude = b.latitude;
        j.longitude = b.longitude;
        j.radiusKm = b.radiusKm;
        j.description = b.description;
        j.requirements = b.requirements;
        j.benefits = b.benefits;
        j.quantity = b.quantity;
        j.deadline = b.deadline;
        j.autoClose = b.autoClose;
        if (b.status != null && !b.status.isEmpty()) j.status = b.status;
        return fill(jobs.save(j));
    }

    /** PUT /api/jobs/{id}/status  body {"status":"OPEN|CLOSED|DRAFT"} */
    @PutMapping("/{id}/status")
    public Job changeStatus(@PathVariable long id, @RequestBody StatusRequest req) {
        Job j = find(id);
        String s = req.status();
        if (!Job.OPEN.equals(s) && !Job.CLOSED.equals(s) && !Job.DRAFT.equals(s))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không hợp lệ");
        j.status = s;
        if (Job.OPEN.equals(s)) {   // mở lại tin đã quá hạn thì gia hạn 30 ngày
            long now = System.currentTimeMillis();
            if (j.deadline < now) j.deadline = now + 30 * DAY;
            if (j.postedAt <= 0) j.postedAt = now;
        }
        return fill(jobs.save(j));
    }

    @PostMapping("/{id}/views")
    public void addView(@PathVariable long id) {
        Job j = find(id);
        j.views++;
        jobs.save(j);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void delete(@PathVariable long id) {
        find(id);
        for (Applicant a : applicants.findByJobId(id)) reviews.deleteByApplicantId(a.id);
        applicants.deleteByJobId(id);
        jobs.deleteById(id);
    }
}
