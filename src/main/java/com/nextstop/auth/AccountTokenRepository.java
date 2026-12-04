package com.nextstop.auth;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface AccountTokenRepository extends JpaRepository<AccountToken,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AccountToken t where t.tokenHash=:hash and t.purpose=:purpose")
    Optional<AccountToken> lockByHashAndPurpose(@Param("hash") String hash,@Param("purpose") AccountToken.Purpose purpose);
    void deleteByUser_IdAndPurposeAndConsumedAtIsNull(Long userId,AccountToken.Purpose purpose);
    Optional<AccountToken> findTopByUser_IdAndPurposeOrderByCreatedAtDesc(Long userId,AccountToken.Purpose purpose);
}
