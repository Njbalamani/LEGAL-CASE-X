package com.legalcasex.security;

import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final LawyerRepository lawyerRepository;

    public CustomUserDetailsService(UserRepository userRepository,
                                     ClientRepository clientRepository,
                                     LawyerRepository lawyerRepository) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.lawyerRepository = lawyerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        Long clientId = clientRepository.findByUserId(user.getId()).map(c -> c.getId()).orElse(null);
        Long lawyerId = lawyerRepository.findByUserId(user.getId()).map(l -> l.getId()).orElse(null);
        return new AppUserPrincipal(user.getId(), user.getEmail(), user.getPasswordHash(),
                user.getFullName(), user.getRole(), user.isEnabled(), clientId, lawyerId);
    }
}
