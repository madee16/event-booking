package tn.iit.eventbooking.userservice.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.iit.eventbooking.userservice.model.User;
import tn.iit.eventbooking.userservice.repository.UserRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;

    public DataInitializer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User sara = new User();
        sara.setName("Sara Ben Ali");
        sara.setEmail("sara@iit.tn");
        userRepository.save(sara);

        User ali = new User();
        ali.setName("Ali Ben Salah");
        ali.setEmail("ali@iit.tn");
        userRepository.save(ali);
    }
}