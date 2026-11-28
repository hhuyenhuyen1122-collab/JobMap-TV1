package com.jobmap.server.repo;

import com.jobmap.server.model.Applicant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicantRepository extends JpaRepository<Applicant, Long> {

    /** jobId = 0, status = "" nghĩa là không lọc. */
    @Query("select a from Applicant a where a.ownerId = :owner and (:jobId = 0 or a.jobId = :jobId) "
            + "and (:status = '' or a.status = :status) "
            + "and (lower(a.name) like lower(concat('%', :kw, '%')) or lower(a.title) like lower(concat('%', :kw, '%')) "
            + "or lower(a.skills) like lower(concat('%', :kw, '%'))) order by a.appliedAt desc")
    List<Applicant> search(@Param("owner") String owner, @Param("jobId") long jobId,
                           @Param("status") String status, @Param("kw") String keyword);

    List<Applicant> findByCandidateIdOrderByAppliedAtDesc(String candidateId);

    long countByJobId(long jobId);

    long countByJobIdAndStatus(long jobId, String status);

    void deleteByJobId(long jobId);

    List<Applicant> findByJobId(long jobId);
}
