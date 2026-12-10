package cvb.backend.repository;

import cvb.backend.model.User;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleIgnoreCaseOrderByFullNameAsc(String role);
    List<User> findByRoleIgnoreCaseAndActiveTrueOrderByFullNameAsc(String role);
    List<User> findByRoleNotIgnoreCaseOrderByFullNameAsc(String role);
}
