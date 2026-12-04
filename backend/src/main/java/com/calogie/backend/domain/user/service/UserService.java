package com.calogie.backend.domain.user.service;

import org.springframework.stereotype.Service;

import com.calogie.backend.domain.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

}
