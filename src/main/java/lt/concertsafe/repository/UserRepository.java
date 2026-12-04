package lt.concertsafe.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import lt.concertsafe.domain.User;

public interface UserRepository extends JpaRepository<User, String> {
}
