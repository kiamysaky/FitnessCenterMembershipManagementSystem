package com.fitness.common;

import com.fitness.common.exception.BusinessException;
import java.nio.charset.StandardCharsets;

/** BCrypt 只接受至多 72 字节的密码。 */
public final class Passwords {
    private static final int BCRYPT_MAX_BYTES = 72;

    private Passwords() {
    }

    public static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES;
    }

    public static void validateLength(String password) {
        if (!fitsBcrypt(password)) {
            throw new BusinessException("密码的 UTF-8 长度不能超过 72 字节");
        }
    }
}
