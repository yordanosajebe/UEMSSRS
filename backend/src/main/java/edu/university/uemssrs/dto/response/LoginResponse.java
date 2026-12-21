package edu.university.uemssrs.dto.response;

import java.util.List;

public class LoginResponse {

    private String message;
    private boolean authenticated;
    private UserResponse user;
    private List<String> authorities;

    public LoginResponse() {
    }

    public LoginResponse(
            String message,
            boolean authenticated,
            UserResponse user,
            List<String> authorities) {

        this.message = message;
        this.authenticated = authenticated;
        this.user = user;
        this.authorities = authorities;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public void setAuthenticated(boolean authenticated) {
        this.authenticated = authenticated;
    }

    public UserResponse getUser() {
        return user;
    }

    public void setUser(UserResponse user) {
        this.user = user;
    }

    public List<String> getAuthorities() {
        return authorities;
    }

    public void setAuthorities(List<String> authorities) {
        this.authorities = authorities;
    }
}