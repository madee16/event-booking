package tn.iit.eventbooking.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.eventbooking.userservice.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);
}