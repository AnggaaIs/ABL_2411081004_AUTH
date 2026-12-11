package com.angga.auth.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.angga.auth.dto.AuthResponse;
import com.angga.auth.dto.LoginRequest;
import com.angga.auth.dto.RegisterRequest;
import com.angga.auth.dto.UserRegisteredEvent;
import com.angga.auth.entity.User;
import com.angga.auth.messaging.UserEventPublisher;
import com.angga.auth.repository.UserRepository;
import com.angga.auth.util.JwtUtil;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class AuthService {

  public static final String DEFAULT_ROLE = "pelanggan";

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private JwtUtil jwtUtil;

  @Autowired
  private UserEventPublisher userEventPublisher;

  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  public AuthResponse register(RegisterRequest request) {
    log.info("Registrasi user baru: {}", request.getUsername());

    if (userRepository.findByUsername(request.getUsername()).isPresent()) {
      log.warn("Registrasi gagal, username sudah dipakai: {}", request.getUsername());
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Username sudah dipakai");
    }

    if (userRepository.findByEmail(request.getEmail()).isPresent()) {
      log.warn("Registrasi gagal, email sudah dipakai: {}", request.getEmail());
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Email sudah dipakai");
    }

    User user = new User(
        request.getUsername(),
        passwordEncoder.encode(request.getPassword()),
        request.getEmail(),
        DEFAULT_ROLE);
    user = userRepository.save(user);

    userEventPublisher.publishUserRegistered(new UserRegisteredEvent(
        user.getId(),
        user.getUsername(),
        user.getEmail(),
        request.getNama(),
        request.getAlamat(),
        request.getJenis_kelamin()));

    log.info("User berhasil terdaftar: {}", user.getUsername());
    return new AuthResponse(jwtUtil.generateToken(user), user.getUsername(), user.getEmail(), user.getRole());
  }

  public AuthResponse login(LoginRequest request) {
    log.info("Login user: {}", request.getUsername());

    User user = userRepository.findByUsername(request.getUsername())
        .orElseThrow(() -> {
          log.warn("Login gagal, user tidak ditemukan: {}", request.getUsername());
          return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Username atau password salah");
        });

    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
      log.warn("Login gagal, password salah untuk user: {}", request.getUsername());
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Username atau password salah");
    }

    log.info("Login berhasil: {}", user.getUsername());
    return new AuthResponse(jwtUtil.generateToken(user), user.getUsername(), user.getEmail(), user.getRole());
  }

}
