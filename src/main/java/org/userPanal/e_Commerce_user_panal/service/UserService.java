package org.userPanal.e_Commerce_user_panal.service;

import jakarta.security.auth.message.AuthException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.dto.SignupRequest;
import org.userPanal.e_Commerce_user_panal.jwt.JwtTokenUtil;
import org.userPanal.e_Commerce_user_panal.model.TblUser;
import org.userPanal.e_Commerce_user_panal.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenUtil jwtUtil;

    private final Map<String, String> otpStore = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> otpTimestamps = new ConcurrentHashMap<>();
    private final Map<String, SignupRequest> pendingSignupDetails = new ConcurrentHashMap<>();

    private static final long OTP_VALID_DURATION_MINUTES = 5;

   @Override
    public UserDetails loadUserByUsername(String mobileNumber) throws UsernameNotFoundException{
           return userRepository.findByMobile(mobileNumber)
               .filter(TblUser::isVerified)
               .orElseThrow(() -> new UsernameNotFoundException
                       ("User not found or not verified: " + mobileNumber));

   }

    private String generateOTP(int length) {
        String digits = "0123456789";
        StringBuilder otp = new StringBuilder(length);
        Random random = new Random();

        for (int i = 0; i < length; i++) {
            otp.append(digits.charAt(random.nextInt(digits.length())));
        }
        return otp.toString();
    }


    @Transactional
    public void initiateSignupAndSendOtp(SignupRequest request)  {
        String mobile = request.getMobile();
        String email = request.getEmail().toLowerCase().trim();
        String username = request.getUsername().toLowerCase().trim();

      int  count = userRepository.checkExitingMobile(mobile);
        if (count > 0 ) {
            throw new IllegalArgumentException("Mobile already exists");
        }

        TblUser user = new TblUser();
            user.setMobile(mobile);
            user.setEmail(email);
            user.setFullName(request.getFullName());
            user.setAddress(request.getAddress());
            user.setUsername(username);
            user.setIsDeleted(false);
            user.setVerified(false);


        String otp = generateOTP(4);
        user.setOtp(otp);
        user.setOtpGeneratedAt(LocalDateTime.now());
        System.out.println("Sending Signup OTP to " + request.getMobile() + ": " + otp);
        userRepository.save(user);


    }

    @Transactional
    public TblUser verifySignupOtp(String mobile, String otpCode)  throws AuthException {
        Optional<TblUser> userOptional = userRepository.findByMobile(mobile);
        if (userOptional.isEmpty()) {
            throw new UsernameNotFoundException("User not found for OTP verification: " + mobile);
        }
        TblUser user = userOptional.get();

        if (user.isVerified()) {
            throw new IllegalArgumentException("User is already verified. Please log in.");
        }

        if (user.getOtp() == null || !user.getOtp().equals(otpCode)) {
            throw new IllegalArgumentException("Invalid OTP.");
        }
        if (user.getOtpGeneratedAt() == null || LocalDateTime.now().isAfter(user.getOtpGeneratedAt().plusMinutes(OTP_VALID_DURATION_MINUTES))) {
            user.setOtp(null);
            user.setOtpGeneratedAt(null);
            userRepository.save(user);
            throw new AuthException("OTP has expired. Please resend OTP.");
        }

        user.setVerified(true);
        user.setOtp(null);
        user.setOtpGeneratedAt(null);
        userRepository.save(user);

        return user;
    }

    @Transactional
    public void resendRegistrationOtp(String mobile) {
        SignupRequest pendingRequest = pendingSignupDetails.get(mobile);
        if (pendingRequest == null) {

            throw new IllegalArgumentException("No pending signup found. Please initiate signup first.");
        }


        String otp = generateOTP(4);
        otpStore.put(mobile, otp);
        otpTimestamps.put(mobile, LocalDateTime.now());

        System.out.println("Resending Registration OTP to " + mobile + ": " + otp);

    }


    @Transactional
    public void initiateLoginOtp(String mobileNumber) {
        Optional<TblUser> userOptional = userRepository.findByMobile(mobileNumber);
        if (userOptional.isEmpty() || !userOptional.get().isVerified()) {
            throw new UsernameNotFoundException("User not found or not verified: " + mobileNumber);
        }
        TblUser user = userOptional.get();
        String otp = generateOTP(4);
        user.setOtp(otp);
        user.setOtpGeneratedAt(LocalDateTime.now());
        userRepository.save(user);
        System.out.println("Login OTP for " + mobileNumber + ": " + otp);
    }

    @Transactional
    public boolean validateLoginOtp(String mobileNumber, String otpCode) {
        Optional<TblUser> userOptional = userRepository.findByMobile(mobileNumber);
        if (userOptional.isPresent()) {
            TblUser user = userOptional.get();

            boolean isOtpValid = user.getOtp() != null &&
                    user.getOtp().equals(otpCode)
                    && user.getOtpGeneratedAt() != null
                    && LocalDateTime.now().isBefore(user.getOtpGeneratedAt().plusMinutes(OTP_VALID_DURATION_MINUTES));

            if (isOtpValid) {
                 user.setOtp(null);
                 user.setOtpGeneratedAt(null);
                 String webToken = jwtUtil.generateToken(user);
                 user.setWebSecurityToken(webToken);
                 userRepository.save(user);
                System.out.println("Login successful. Token generated: " + webToken);
                return true;
            }
        }
        return false;
    }

    @Transactional
    public void resendLoginOtp(String mobileNumber) {
        initiateLoginOtp(mobileNumber);
    }


    public TblUser findUserByMobile(String mobile) {
        return userRepository.findByMobile(mobile)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with mobile: " + mobile));
    }
    public TblUser findUserById(Long userId) {
        return null;
    }
}
