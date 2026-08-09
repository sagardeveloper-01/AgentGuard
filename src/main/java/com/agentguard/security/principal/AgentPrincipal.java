package com.agentguard.security.principal;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class AgentPrincipal implements UserDetails {

    private final String agentId;
    private final String ownerUserId;
    private final String role;
    private final Collection<? extends GrantedAuthority> authorities;

    public AgentPrincipal(String agentId, String ownerUserId, String role) {
        this.agentId = agentId;
        this.ownerUserId = ownerUserId;
        this.role = role != null ? role : "ROLE_AGENT";
        this.authorities = List.of(new SimpleGrantedAuthority(this.role.startsWith("ROLE_") ? this.role : "ROLE_" + this.role));
    }

    public String getAgentId() { return agentId; }
    public String getOwnerUserId() { return ownerUserId; }
    public String getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }

    @Override
    public String getPassword() { return null; }

    @Override
    public String getUsername() { return "agent:" + agentId; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }
}
