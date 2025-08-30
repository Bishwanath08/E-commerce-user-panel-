package org.userPanal.e_Commerce_user_panal.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.userPanal.e_Commerce_user_panal.model.TblUser;

import java.util.Collection;
import java.util.Collections;
import java.util.stream.Collectors;


public class MyUserDetails implements UserDetails {

    private TblUser user;

    public MyUserDetails(TblUser user){
        this.user = user;
    }

    public Long getUserId() {
        return user.getId();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String userRole = user.getRole();
        if (userRole == null || userRole.trim().isEmpty()) {
            return Collections.emptyList();
        }


        return Collections.singletonList(new SimpleGrantedAuthority(userRole));
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public TblUser getTblUser() {
        return user;
    }
}
