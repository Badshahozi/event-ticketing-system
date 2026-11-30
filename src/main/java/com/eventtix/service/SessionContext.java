package com.eventtix.service;

import com.eventtix.domain.Role;

/** Who is using the application right now. Passed explicitly to the proxies, not a global. */
public class SessionContext {
    private Role role;
    private String username;

    public SessionContext(Role role, String username) {
        this.role = role;
        this.username = username;
    }

    public Role role() { return role; }
    public String username() { return username; }

    public void switchTo(Role role, String username) {
        this.role = role;
        this.username = username;
    }
}
