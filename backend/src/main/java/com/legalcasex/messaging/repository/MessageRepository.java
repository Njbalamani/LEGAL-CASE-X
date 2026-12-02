package com.legalcasex.messaging.repository;

import com.legalcasex.messaging.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByRecipientIdOrderBySentAtDesc(Long recipientId, Pageable pageable);

    Page<Message> findBySenderIdOrderBySentAtDesc(Long senderId, Pageable pageable);

    @Query("""
            select m from Message m
            where (m.sender.id = :userId and m.recipient.id = :otherId)
               or (m.sender.id = :otherId and m.recipient.id = :userId)
            order by m.sentAt desc
            """)
    Page<Message> conversation(@Param("userId") Long userId, @Param("otherId") Long otherId,
                               Pageable pageable);

    long countByRecipientIdAndReadFalse(Long recipientId);
}
