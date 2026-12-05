package com.project.riverbed.domain.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("Deve buscar usuário por id delegando ao repositório")
    void shouldFindById() {
        UUID id = UUID.randomUUID();
        User user = User.builder().id(id).name("Alice").email("alice@example.com").build();
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        Optional<User> result = userService.findById(id);

        assertTrue(result.isPresent());
        assertEquals(user, result.get());
        verify(userRepository).findById(id);
    }

    @Test
    @DisplayName("Deve buscar usuário por e-mail delegando ao repositório")
    void shouldFindByEmail() {
        User user = User.builder().id(UUID.randomUUID()).email("alice@example.com").build();
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        Optional<User> result = userService.findByEmail("alice@example.com");

        assertTrue(result.isPresent());
        assertEquals(user, result.get());
        verify(userRepository).findByEmail("alice@example.com");
    }

    @Test
    @DisplayName("Deve buscar usuário por username delegando ao repositório")
    void shouldFindByUsername() {
        User user = User.builder().id(UUID.randomUUID()).username("alice").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        Optional<User> result = userService.findByUsername("alice");

        assertTrue(result.isPresent());
        assertEquals(user, result.get());
        verify(userRepository).findByUsername("alice");
    }

    @Test
    @DisplayName("Deve verificar existência por id delegando ao repositório")
    void shouldCheckExistsById() {
        UUID id = UUID.randomUUID();
        when(userRepository.existsById(id)).thenReturn(true);

        assertTrue(userService.existsById(id));
        verify(userRepository).existsById(id);
    }

    @Test
    @DisplayName("Deve verificar existência por e-mail delegando ao repositório")
    void shouldCheckExistsByEmail() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertTrue(userService.existsByEmail("alice@example.com"));
        verify(userRepository).existsByEmail("alice@example.com");
    }

    @Test
    @DisplayName("Deve salvar usuário delegando ao repositório")
    void shouldSaveUser() {
        User user = User.builder().name("Alice").email("alice@example.com").build();
        when(userRepository.save(user)).thenReturn(user);

        User saved = userService.save(user);

        assertEquals(user, saved);
        verify(userRepository).save(user);
    }
}
