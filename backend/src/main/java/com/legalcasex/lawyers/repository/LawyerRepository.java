package com.legalcasex.lawyers.repository;

import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.lawyers.entity.Lawyer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LawyerRepository extends JpaRepository<Lawyer, Long> {

    Optional<Lawyer> findByUserId(Long userId);

    Optional<Lawyer> findByBarNumber(String barNumber);

    boolean existsByBarNumber(String barNumber);

    @EntityGraph(attributePaths = {"user"})
    @Query("select distinct l from Lawyer l left join l.specializations s "
            + "where (:keyword is null or lower(l.user.fullName) like lower(concat('%', :keyword, '%')) "
            + "or lower(l.barNumber) like lower(concat('%', :keyword, '%'))) "
            + "and (:specialization is null or lower(s) like lower(concat('%', :specialization, '%'))) "
            + "and (:availability is null or l.availability = :availability)")
    Page<Lawyer> search(@Param("keyword") String keyword,
                        @Param("specialization") String specialization,
                        @Param("availability") AvailabilityStatus availability,
                        Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    List<Lawyer> findAllByOrderByUserFullNameAsc();
}
