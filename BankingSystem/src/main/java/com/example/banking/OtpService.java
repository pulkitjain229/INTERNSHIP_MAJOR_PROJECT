package com.example.banking;

import java.security.SecureRandom;

public class OtpService {
    private String currentOtp;

    public String generateOtp() {
        SecureRandom random = new SecureRandom();
        int number = 100000 + random.nextInt(900000);
        currentOtp = String.valueOf(number);
        return currentOtp;
    }

    public boolean verifyOtp(String enteredOtp) {
        if (currentOtp == null) {
            return false;
        }
        boolean result = currentOtp.equals(enteredOtp);
        if (result) {
            currentOtp = null;
        }
        return result;
    }
}
