package com.legalcasex.courts.repository;

import com.legalcasex.courts.entity.Court;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourtRepository extends JpaRepository<Court, Long> {

    Optional<Court> findByCourtCode(String courtCode);

    boolean existsByNameIgnoreCase(String name);

    List<Court> findByActiveTrueOrderByNameAsc();

    @Query("""
            select c from Court c
            where (:keyword is null or lower(c.name) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(c.city, '')) like lower(concat('%', :keyword, '%')))
              and (:courtType is null or lower(c.courtType) = lower(:courtType))
            """)
    Page<Court> search(@Param("keyword") String keyword,
                       @Param("courtType") String courtType,
                       Pageable pageable);
}
