package com.ndt.ecommerce.user.specification;

import com.ndt.ecommerce.role.entity.Role;
import com.ndt.ecommerce.role.enums.RoleName;
import com.ndt.ecommerce.user.entity.User;
import com.ndt.ecommerce.user.enums.UserStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public class UserSpecification {

    public static Specification<User> buildSpecification(String keyword, UserStatus status, RoleName roleName) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(keyword)) {
                String likeKeyword = "%" + keyword.trim().toLowerCase() + "%";
                Predicate emailPredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), likeKeyword);
                Predicate fullNamePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("fullName")), likeKeyword);
                Predicate phonePredicate = criteriaBuilder.like(criteriaBuilder.lower(root.get("phoneNumber")), likeKeyword);
                
                predicates.add(criteriaBuilder.or(emailPredicate, fullNamePredicate, phonePredicate));
            }

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if (roleName != null) {
                Join<User, Role> roleJoin = root.join("roles");
                predicates.add(criteriaBuilder.equal(roleJoin.get("name"), roleName));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
