package org.bbyriny.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.bbyriny.backend.entity.ImportOperation;

import java.util.List;
import java.util.Optional;
import java.time.Instant;
import org.bbyriny.backend.entity.ImportStatus;

@Repository
public interface ImportOperationRepository extends JpaRepository<ImportOperation, Long> {

    List<ImportOperation> findAllByOrderByIdDesc();

    List<ImportOperation> findByUsernameOrderByIdDesc(String username);

    List<ImportOperation> findByStatusInAndCleanupCompletedFalseAndObjectKeyIsNotNullAndStartedAtBefore(
            List<ImportStatus> statuses, Instant before);

    List<ImportOperation> findByObjectKeyInAndStatusNotAndStartedAtBefore(
            List<String> keys, ImportStatus status, Instant before);

    @Query(value = "select * from import_operation where id = :id for update skip locked", nativeQuery = true)
    Optional<ImportOperation> findLockedById(@Param("id") Long id);
}
