package org.userPanal.e_Commerce_user_panal.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.repository.UserRepository;

@Service
@Primary
public class MyUserDetailsService{

    @Autowired
    private UserRepository userRepository;

//    @Override
//    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
//        TblUser user = userRepository.findByUsername(username)
//                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
//        return new MyUserDetails(user);
//    }
}

