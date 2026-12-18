package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.aiplatform.middleware.application.port.out.user.UserSearchCriteria;
import com.aiplatform.middleware.domain.user.PlatformRole;

/** Translates {@link UserSearchCriteria} into a JPA criteria query. */
final class UserSpecifications {

    private static final char ESCAPE = '\\';

    private UserSpecifications() {
    }

    static Specification<UserJpaEntity> matching(UserSearchCriteria criteria) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            criteria.text().ifPresent(text -> {
                String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(builder.or(
                    builder.like(builder.lower(root.get("email")), pattern, ESCAPE),
                    builder.like(builder.lower(root.get("firstName")), pattern, ESCAPE),
                    builder.like(builder.lower(root.get("lastName")), pattern, ESCAPE)
                ));
            });
            criteria.status().ifPresent(status ->
                predicates.add(builder.equal(root.get("status"), status.name())));
            if (criteria.platformAdminOnly()) {
                predicates.add(builder.equal(root.get("platformRole"), PlatformRole.PLATFORM_ADMIN.name()));
            }

            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** "50%_off" must match literally, not as wildcards. */
    static String escapeLike(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (char character : value.toCharArray()) {
            if (character == ESCAPE || character == '%' || character == '_') {
                escaped.append(ESCAPE);
            }
            escaped.append(character);
        }
        return escaped.toString();
    }
}
