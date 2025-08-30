package org.userPanal.e_Commerce_user_panal.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    private String mobileNumber;
    private String otp;
}
