package com.jobmap.server.web;

import com.jobmap.server.model.Company;
import com.jobmap.server.repo.CompanyRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {
    private final CompanyRepository companies;

    public CompanyController(CompanyRepository companies) {
        this.companies = companies;
    }

    /** Trả về hồ sơ công ty của owner; chưa có thì tạo hồ sơ trống. */
    @GetMapping("/{ownerId}")
    public Company get(@PathVariable String ownerId) {
        return companies.findByOwnerId(ownerId).orElseGet(() -> {
            Company c = new Company();
            c.ownerId = ownerId;
            return companies.save(c);
        });
    }

    @PutMapping("/{ownerId}")
    public Company update(@PathVariable String ownerId, @RequestBody Company b) {
        Company c = get(ownerId);
        c.name = b.name;
        c.shortName = b.shortName;
        if (!c.verified) c.taxCode = b.taxCode;   // MST đã xác thực thì không cho sửa
        c.industry = b.industry;
        c.size = b.size;
        c.foundedYear = b.foundedYear;
        c.website = b.website;
        c.address = b.address;
        c.latitude = b.latitude;
        c.longitude = b.longitude;
        c.description = b.description;
        c.benefits = b.benefits;
        c.logoUri = b.logoUri;
        c.coverUri = b.coverUri;
        return companies.save(c);
    }
}
