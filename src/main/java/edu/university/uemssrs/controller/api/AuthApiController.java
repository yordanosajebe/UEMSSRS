package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.request.LoginRequest;
import edu.university.uemssrs.dto.request.RegisterRequest;
import edu.university.uemssrs.dto.response.LoginResponse;
import edu.university.uemssrs.dto.response.UserResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.service.RegistrationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST endpoints for authentication, registration, and CSRF token retrieval.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private static final Logger logger =
            LoggerFactory.getLogger(AuthApiController.class);

    private final AuthenticationManager authenticationManager;
    private final RegistrationService registrationService;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final HttpSessionCsrfTokenRepository csrfTokenRepository;

    private final SecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy =
            new ChangeSessionIdAuthenticationStrategy();
    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    public AuthApiController(
            AuthenticationManager authenticationManager,
            RegistrationService registrationService,
            UserRepository userRepository,
            UserMapper userMapper,
            HttpSessionCsrfTokenRepository csrfTokenRepository) {

        this.authenticationManager = authenticationManager;
        this.registrationService = registrationService;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.csrfTokenRepository = csrfTokenRepository;
    }

    @GetMapping("/csrf")
    public Map<String, String> getCsrfToken(CsrfToken csrfToken) {
        Map<String, String> response = new LinkedHashMap<>();
        response.put("token", csrfToken.getToken());
        response.put("headerName", csrfToken.getHeaderName());
        response.put("parameterName", csrfToken.getParameterName());
        return response;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        User registeredUser = registrationService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userMapper.toResponse(registeredUser));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        try {
            Authentication authenticationRequest =
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.getUsernameOrEmail().trim(),
                            request.getPassword()
                    );

            Authentication authentication =
                    authenticationManager.authenticate(authenticationRequest);

            User user = userRepository
                    .findByUsernameAndEnabledTrue(authentication.getName())
                    .orElseThrow(() -> new IllegalStateException(
                            "Authenticated user could not be loaded."
                    ));

            sessionAuthenticationStrategy.onAuthentication(
                    authentication,
                    httpRequest,
                    httpResponse
            );

            SecurityContext context = securityContextHolderStrategy.createEmptyContext();
            context.setAuthentication(authentication);
            securityContextHolderStrategy.setContext(context);
            securityContextRepository.saveContext(context, httpRequest, httpResponse);

            csrfTokenRepository.saveToken(null, httpRequest, httpResponse);

            List<String> authorities = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .toList();

            LoginResponse response = new LoginResponse(
                    "Login successful.",
                    true,
                    userMapper.toResponse(user),
                    authorities
            );

            return ResponseEntity.ok(response);

        } catch (AuthenticationException exception) {
            logger.warn("API login authentication failed: {}", exception.getClass().getSimpleName());
            securityContextHolderStrategy.clearContext();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid username/email or password."));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        new SecurityContextLogoutHandler().logout(httpRequest, httpResponse, authentication);
        return ResponseEntity.ok(Map.of("message", "Signed out successfully."));
    }
}
