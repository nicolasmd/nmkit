package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.out.user.UserSearchCriteria;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;

public class UserPersistenceAdapter implements UserRepository {

    private final UserJpaRepository repository;
    private final UserMapper mapper;

    public UserPersistenceAdapter(
        UserJpaRepository repository,
        UserMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void save(User user) {
        UserJpaEntity entity = mapper.toEntity(user);
        repository.save(entity);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return repository.existsByEmail(email.value());
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return repository.findByEmail(email.value())
            .map(mapper::toDomain);
    }

    @Override
    public Optional<User> findById(UserId id) {
        return repository.findById(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public boolean existsById(UserId id) {
        return repository.existsById(id.value());
    }

    @Override
    public List<User> findAllByIds(List<UserId> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }

        List<UUID> uuids = ids.stream()
            .map(UserId::value)
            .toList();

        // One "WHERE id IN (...)" query instead of one query per user
        return repository.findAllById(uuids)
            .stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public List<User> findPage(UserSearchCriteria criteria, int page, int size) {
        // Newest first; id as tie-breaker so pages are stable
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

        return repository.findAll(UserSpecifications.matching(criteria), PageRequest.of(page, size, sort))
            .stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public long count(UserSearchCriteria criteria) {
        return repository.count(UserSpecifications.matching(criteria));
    }

    @Override
    public List<User> lockActivePlatformAdmins() {
        return repository.findByRoleAndStatusForUpdate(
                PlatformRole.PLATFORM_ADMIN.name(), UserStatus.ACTIVE.name())
            .stream()
            .map(mapper::toDomain)
            .toList();
    }
}
