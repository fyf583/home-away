package com.fyf.utils;

import java.util.Random;

public class CaptchaUtil {

    public static String get4NumCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    public static String getCaptchaKey() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }
}
