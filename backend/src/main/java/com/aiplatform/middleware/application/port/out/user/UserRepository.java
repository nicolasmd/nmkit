package com.aiplatform.middleware.application.port.out.user;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

public interface UserRepository {

    boolean existsByEmail(Email email);

    void save(User user);

    Optional<User> findByEmail(Email email);

    Optional<User> findById(UserId id);

    boolean existsById(UserId id);

    /** Users with these ids, in no particular order; unknown ids are ignored. */
    List<User> findAllByIds(List<UserId> ids);

    /**
     * One page of matching users, newest first (id as tie-breaker).
     *
     * @param page zero-based page index
     */
    List<User> findPage(UserSearchCriteria criteria, int page, int size);

    long count(UserSearchCriteria criteria);

    /**
     * Active platform administrators, rows locked until the end of the
     * current transaction ({@code SELECT ... FOR UPDATE}, in id order).
     * Serializes the "at least one active administrator" check: of two
     * concurrent removals, the second one sees the first. Must be called
     * inside a transaction.
     */
    List<User> lockActivePlatformAdmins();
}
