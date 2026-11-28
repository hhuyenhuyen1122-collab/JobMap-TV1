package com.jobmap.server.repo;

import com.jobmap.server.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    /** owner = "" và status = "" nghĩa là không lọc. */
    @Query("select j from Job j where (:owner = '' or j.ownerId = :owner) and (:status = '' or j.status = :status) "
            + "and (lower(j.title) like lower(concat('%', :kw, '%')) or lower(j.code) like lower(concat('%', :kw, '%'))) "
            + "order by j.postedAt desc, j.id desc")
    List<Job> search(@Param("owner") String owner, @Param("status") String status, @Param("kw") String keyword);

    List<Job> findByStatus(String status);

    @Modifying
    @Transactional
    @Query("update Job j set j.status = 'CLOSED' where j.status = 'OPEN' and j.autoClose = true "
            + "and j.deadline > 0 and j.deadline < :now")
    int closeExpired(@Param("now") long now);
}
