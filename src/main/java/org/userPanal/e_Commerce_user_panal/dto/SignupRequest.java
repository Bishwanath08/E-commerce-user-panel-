package org.userPanal.e_Commerce_user_panal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SignupRequest {

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Please provide valid mobile number.")
    private String mobileNumber;


    @NotBlank(message = "userName cannot be empty")
    private  String username;

    @NotBlank(message = "firstName cannot be empty")
    private String fullName;

    @NotEmpty(message = "Email cannot be empty")
    @Email(message = "Invalid email format")
    @Pattern(regexp = "^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$", message = "Invalid email address.")
    @Email
    private String email;

    private  String otp;

    private String address;
    private String city;
    private String zipCode;
}
