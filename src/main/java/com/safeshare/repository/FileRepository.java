package com.safeshare.repository;

import com.safeshare.model.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, Long> {

    Optional<FileEntity> findByCode(String code);

    boolean existsByCode(String code);

    /** Used by the automatic cleanup scheduler to remove expired files. */
    @Transactional
    void deleteByExpiresAtBefore(LocalDateTime dateTime);

    /** Count how many files are currently expired (useful for monitoring). */
    long countByExpiresAtBefore(LocalDateTime dateTime);

    /** Find all expired files (if you want to log them before deletion). */
    List<FileEntity> findByExpiresAtBefore(LocalDateTime dateTime);
}
