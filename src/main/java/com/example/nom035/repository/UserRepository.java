package com.example.nom035.repository;

import com.example.nom035.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;


import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByEmployeeId(Long employeeId);
    List<User> findByEmployeeIdIn(Collection<Long> employeeIds);
    List<User> findByCompanyId(Long companyId);
}
