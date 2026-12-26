package tn.iit.eventbooking.userservice.service;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.eventbooking.userservice.dto.UserDTO;
import tn.iit.eventbooking.userservice.exception.ConflictException;
import tn.iit.eventbooking.userservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.userservice.model.User;
import tn.iit.eventbooking.userservice.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void createSavesUserWhenEmailIsNew() {
        when(userRepository.existsByEmail("sara@iit.tn")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user(1L, "Sara Ben Ali", "sara@iit.tn"));

        UserDTO created = userService.create(new UserDTO(null, "Sara Ben Ali", "sara@iit.tn"));

        assertEquals(1L, created.getId());
        assertEquals("Sara Ben Ali", created.getName());
        assertEquals("sara@iit.tn", created.getEmail());
    }

    @Test
    void createThrowsConflictWhenEmailExists() {
        when(userRepository.existsByEmail("sara@iit.tn")).thenReturn(true);
        UserDTO dto = new UserDTO(null, "Another Sara", "sara@iit.tn");

        assertThrows(ConflictException.class, () -> userService.create(dto));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateThrowsConflictWhenEmailBelongsToAnotherUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, "Sara Ben Ali", "sara@iit.tn")));
        when(userRepository.existsByEmail("ali@iit.tn")).thenReturn(true);
        UserDTO dto = new UserDTO(null, "Sara Ben Ali", "ali@iit.tn");

        assertThrows(ConflictException.class, () -> userService.update(1L, dto));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateSucceedsWhenUserKeepsOwnEmail() {
        User sara = user(1L, "Sara Ben Ali", "sara@iit.tn");
        when(userRepository.findById(1L)).thenReturn(Optional.of(sara));
        when(userRepository.save(sara)).thenReturn(sara);

        UserDTO updated = userService.update(1L, new UserDTO(null, "Sara Updated", "sara@iit.tn"));

        assertEquals("Sara Updated", updated.getName());
        assertEquals("sara@iit.tn", updated.getEmail());
    }

    @Test
    void findByIdThrowsWhenUserDoesNotExist() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.findById(99L));
    }

    @Test
    void deleteThrowsWhenUserDoesNotExist() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.delete(99L));
    }

    private User user(Long id, String name, String email) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        return user;
    }
}