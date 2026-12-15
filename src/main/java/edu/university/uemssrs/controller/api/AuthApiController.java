package edu.university.uemssrs.controller.api;

import edu.university.uemssrs.dto.mapper.UserMapper;
import edu.university.uemssrs.dto.request.LoginRequest;
import edu.university.uemssrs.dto.request.RegisterRequest;
import edu.university.uemssrs.dto.response.LoginResponse;
import edu.university.uemssrs.dto.response.UserResponse;
import edu.university.uemssrs.entity.User;
import edu.university.uemssrs.repository.UserRepository;
import edu.university.uemssrs.security.ClientIpResolver;
import edu.university.uemssrs.service.AuditEventService;
import edu.university.uemssrs.service.RegistrationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;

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
    private final AuditEventService auditEventService;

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
        this(
                authenticationManager,
                registrationService,
                userRepository,
                userMapper,
                csrfTokenRepository,
                null
        );
    }

    @Autowired
    public AuthApiController(
            AuthenticationManager authenticationManager,
            RegistrationService registrationService,
            UserRepository userRepository,
            UserMapper userMapper,
            HttpSessionCsrfTokenRepository csrfTokenRepository,
            ObjectProvider<AuditEventService> auditEventServiceProvider) {

        this.authenticationManager = authenticationManager;
        this.registrationService = registrationService;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.csrfTokenRepository = csrfTokenRepository;
        this.auditEventService = auditEventServiceProvider == null
                ? null
                : auditEventServiceProvider.getIfAvailable();
    }

    @GetMapping("/csrf")
    public Map<String, String> getCsrfToken(CsrfToken csrfToken) {
        Map<String, String> response = new LinkedHashMap<>();
        response.put("token", csrfToken.getToken());
        response.put("headerName", csrfToken.getHeaderName());
        response.put("parameterName", csrfToken.getParameterName());
        return response;
    }

    @GetMapping("/me")
    public ResponseEntity<LoginResponse> getCurrentSession(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository
                .findByUsernameAndEnabledTrue(authentication.getName())
                .orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return ResponseEntity.ok(new LoginResponse(
                "Authenticated.",
                true,
                userMapper.toResponse(user),
                authorities
        ));
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        User registeredUser = registrationService.register(request);
        if (auditEventService != null) {
            auditEventService.recordEvent(
                    registeredUser,
                    "USER_REGISTERED",
                    "User",
                    registeredUser.getId() != null ? registeredUser.getId().toString() : null,
                    "User registered with username: " + registeredUser.getUsername(),
                    ClientIpResolver.resolve(httpRequest)
            );
        }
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

            if (auditEventService != null) {
                auditEventService.recordEvent(
                        user,
                        "USER_LOGIN_SUCCESS",
                        "User",
                        user.getId() != null ? user.getId().toString() : null,
                        "Successful sign-in for username: " + user.getUsername(),
                        ClientIpResolver.resolve(httpRequest)
                );
            }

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

            if (auditEventService != null) {
                auditEventService.recordEvent(
                        null,
                        "USER_LOGIN_FAILED",
                        "User",
                        null,
                        "Failed sign-in attempt for identifier: " + request.getUsernameOrEmail().trim(),
                        ClientIpResolver.resolve(httpRequest)
                );
            }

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
