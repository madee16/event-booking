package tn.iit.eventbooking.userservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import tn.iit.eventbooking.userservice.dto.UserDTO;
import tn.iit.eventbooking.userservice.exception.ConflictException;
import tn.iit.eventbooking.userservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.userservice.model.User;
import tn.iit.eventbooking.userservice.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserDTO> findAll() {
        List<UserDTO> users = new ArrayList<>();
        for (User user : userRepository.findAll()) {
            users.add(toDTO(user));
        }
        return users;
    }

    public UserDTO findById(Long id) {
        return toDTO(findUser(id));
    }

    public UserDTO create(UserDTO dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new ConflictException("User with email " + dto.getEmail() + " already exists");
        }
        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        return toDTO(userRepository.save(user));
    }

    public UserDTO update(Long id, UserDTO dto) {
        User user = findUser(id);
        if (!dto.getEmail().equals(user.getEmail()) && userRepository.existsByEmail(dto.getEmail())) {
            throw new ConflictException("User with email " + dto.getEmail() + " already exists");
        }
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        return toDTO(userRepository.save(user));
    }

    public void delete(Long id) {
        User user = findUser(id);
        userRepository.delete(user);
    }

    private User findUser(Long id) {
        Optional<User> user = userRepository.findById(id);
        if (user.isEmpty()) {
            throw new ResourceNotFoundException("User " + id + " not found");
        }
        return user.get();
    }

    private UserDTO toDTO(User user) {
        return new UserDTO(user.getId(), user.getName(), user.getEmail());
    }
}






