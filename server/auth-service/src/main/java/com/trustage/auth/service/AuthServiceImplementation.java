package com.trustage.auth.service;

import com.trustage.auth.dto.request.RegisterRequest;
import com.trustage.auth.dto.response.UserResponse;
import com.trustage.auth.entity.User;
import com.trustage.auth.exception.EmailAlreadyExistsException;
import com.trustage.auth.exception.PhoneAlreadyExistsException;
import com.trustage.auth.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImplementation implements AuthService{
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PhoneNumberNormalizer phoneNumberNormalizer;
    private final EmailNormalizer emailNormalizer;
    private final EmailVerificationService emailVerificationService;

    AuthServiceImplementation(UserRepository userRepository,
                              PasswordEncoder passwordEncoder,
                              PhoneNumberNormalizer phoneNumberNormalizer,
                              EmailNormalizer emailNormalizer,
                              EmailVerificationService emailVerificationService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.phoneNumberNormalizer = phoneNumberNormalizer;
        this.emailNormalizer = emailNormalizer;
        this.emailVerificationService = emailVerificationService;
    }

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = emailNormalizer.normalize(request.email());
        String phoneNumber = phoneNumberNormalizer.normalize(request.phoneNumber());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new PhoneAlreadyExistsException(phoneNumber);
        }

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);
        user.setPasswordHash(passwordEncoder.encode(request.password()));

        User savedUser = userRepository.save(user);
        emailVerificationService.sendVerification(savedUser);
        return UserResponse.from(savedUser);
    }
}
