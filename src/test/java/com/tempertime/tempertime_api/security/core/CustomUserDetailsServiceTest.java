package com.tempertime.tempertime_api.security.core;

import com.tempertime.tempertime_api.common.normalizer.InputNormalizer;
import com.tempertime.tempertime_api.users.data.UserTestDataProvider;
import com.tempertime.tempertime_api.users.domain.User;
import com.tempertime.tempertime_api.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private InputNormalizer inputNormalizer;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void shouldFindUserBySameNormalizedEmail_whenEmailDiffersInCaseAndSpacing() {

        User user = UserTestDataProvider.user(1L);

        when(inputNormalizer.normalizeEmail(anyString())).thenCallRealMethod();
        when(userRepository.findByEmail("john@x.com")).thenReturn(Optional.of(user));

        customUserDetailsService.loadUserByUsername("  John@X.com ");
        customUserDetailsService.loadUserByUsername("john@x.com");

        verify(userRepository, times(2)).findByEmail("john@x.com");
    }

    @Test
    void shouldThrowUsernameNotFoundException_whenUserDoesNotExist() {

        when(inputNormalizer.normalizeEmail(anyString())).thenCallRealMethod();
        when(userRepository.findByEmail("john@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customUserDetailsService.loadUserByUsername("John@X.com"))
                .isInstanceOf(UsernameNotFoundException.class);

        verify(userRepository).findByEmail("john@x.com");
    }
}
