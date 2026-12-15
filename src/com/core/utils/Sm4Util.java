package com.core.utils;

import com.sansec.crypto.engines.SM4Engine;
import com.sansec.crypto.modes.CBCBlockCipher;
import com.sansec.crypto.paddings.PKCS7Padding;
import com.sansec.crypto.paddings.PaddedBufferedBlockCipher;
import com.sansec.crypto.params.KeyParameter;
import com.sansec.crypto.params.ParametersWithIV;
import com.sansec.util.encoders.Hex;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import java.security.Security;

import com.sansec.jcajce.provider.symmetric.HsmSecretKeySpec;
import com.sansec.jce.provider.SwxaProvider;

/**
 * SM4 对称加解密工具类。
 *
 * <p>本类提供两套 SM4/CBC/PKCS7Padding 实现，均来自三未信安 JCE SDK
 * （swxajce_v5.3.3.26.jar）：</p>
 * <ol>
 *   <li><b>纯软件实现</b>（{@code encrypt}/{@code decrypt}）：直接调用 SDK 的轻量级
 *       加密 API（SM4Engine + CBCBlockCipher + PaddedBufferedBlockCipher），
 *       不初始化 Provider、不连接密码设备，可在无密码卡/密码机的环境运行。main 函数默认使用此方式。</li>
 *   <li><b>硬件实现</b>（{@code encryptByHsm}/{@code decryptByHsm}）：经 SwxaProvider
 *       调用密码卡/密码机，需 swsds.ini 中配置的设备可达，适用于密钥不出设备的场景。</li>
 * </ol>
 *
 * <p>密钥与 IV 均为 16 字节。示例值取自 SDK 官方 demo，实际项目应替换为受保护的配置值。</p>
 */
public class Sm4Util {

    /** JCE Provider 名称，取 SDK 常量以避免硬编码拼写错误。 */
    private static final String PROVIDER_NAME = SwxaProvider.PROVIDER_NAME;

    /** SM4 密钥算法名称。 */
    private static final String KEY_ALGORITHM = "SM4";

    /** 硬件方案的算法转换模式：算法/模式/填充。 */
    private static final String TRANSFORMATION = "SM4/CBC/PKCS5Padding";

    /** 16 字节 SM4 密钥示例值（SDK demo 示例，实际项目须替换）。 */
    private static final byte[] DEFAULT_KEY = Hex.decode("297125533b3b45571f404245597b1b57");

    /** 16 字节 CBC 初始值 IV 示例值（须为 16 字节，实际项目须替换）。 */
    private static final byte[] DEFAULT_IV = Hex.decode("ab5df51f6f05f8a1c3cc17acacacacac");

    // =====================================================================
    // 方案一：纯软件实现（无需密码设备，main 函数默认使用）
    // =====================================================================

    /**
     * 纯软件 SM4 加解密核心方法。
     *
     * @param forEncryption true 表示加密，false 表示解密
     * @param key           16 字节密钥
     * @param iv            16 字节初始值
     * @param input         待处理数据（加密时为明文，解密时为密文）
     * @return 处理结果（加密时为密文，解密时为明文）
     * @throws Exception 加解密过程中的异常
     */
    private static byte[] crypt(boolean forEncryption, byte[] key, byte[] iv, byte[] input)
            throws Exception {
        PaddedBufferedBlockCipher cipher = new PaddedBufferedBlockCipher(
                new CBCBlockCipher(new SM4Engine()), new PKCS7Padding());
        cipher.init(forEncryption, new ParametersWithIV(new KeyParameter(key), iv));
        byte[] out = new byte[cipher.getOutputSize(input.length)];
        int len = cipher.processBytes(input, 0, input.length, out, 0);
        len += cipher.doFinal(out, len);
        byte[] result = new byte[len];
        System.arraycopy(out, 0, result, 0, len);
        return result;
    }

    /**
     * 纯软件 SM4 加密。
     *
     * @param plain 明文字节数组
     * @param key   16 字节密钥
     * @param iv    16 字节初始值
     * @return 密文字节数组
     * @throws Exception 加解密异常
     */
    public static byte[] encrypt(byte[] plain, byte[] key, byte[] iv) throws Exception {
        return crypt(true, key, iv, plain);
    }

    /**
     * 纯软件 SM4 解密。
     *
     * @param cipherText 密文字节数组
     * @param key        16 字节密钥
     * @param iv         16 字节初始值
     * @return 明文字节数组
     * @throws Exception 加解密异常
     */
    public static byte[] decrypt(byte[] cipherText, byte[] key, byte[] iv) throws Exception {
        return crypt(false, key, iv, cipherText);
    }

    // =====================================================================
    // 方案二：经 Provider 调用密码卡/密码机的硬件实现（可选）
    // =====================================================================

    /** 注册 SwxaProvider；已注册则跳过。硬件方案专用。 */
    private static void ensureProvider() {
        if (Security.getProvider(PROVIDER_NAME) == null) {
            Security.addProvider(new SwxaProvider());
        }
    }

    /**
     * 由外部传入的 16 字节密钥值构造 SM4 密钥对象（硬件方案使用）。
     *
     * @param keyValue 16 字节密钥值
     * @return SM4 密钥对象
     */
    public static SecretKey buildKey(byte[] keyValue) {
        // 第一个参数为密钥索引：0 表示使用外部密钥（密钥值由调用方提供）。
        return new HsmSecretKeySpec(0, keyValue, KEY_ALGORITHM);
    }

    /**
     * 硬件 SM4 加密（经密码卡/密码机）。
     *
     * @param plain    明文字节数组
     * @param keyValue 16 字节密钥值
     * @return 密文字节数组
     * @throws Exception 设备连接或加解密异常
     */
    public static byte[] encryptByHsm(byte[] plain, byte[] keyValue) throws Exception {
        ensureProvider();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION, PROVIDER_NAME);
        cipher.init(Cipher.ENCRYPT_MODE, buildKey(keyValue), new IvParameterSpec(DEFAULT_IV));
        return cipher.doFinal(plain);
    }

    /**
     * 硬件 SM4 解密（经密码卡/密码机）。
     *
     * @param cipherText 密文字节数组
     * @param keyValue   16 字节密钥值
     * @return 明文字节数组
     * @throws Exception 设备连接或加解密异常
     */
    public static byte[] decryptByHsm(byte[] cipherText, byte[] keyValue) throws Exception {
        ensureProvider();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION, PROVIDER_NAME);
        cipher.init(Cipher.DECRYPT_MODE, buildKey(keyValue), new IvParameterSpec(DEFAULT_IV));
        return cipher.doFinal(cipherText);
    }

    // =====================================================================
    // 主函数：演示加密与解密闭环
    // =====================================================================

    /**
     * 主函数：演示 SM4 加密与解密的完整闭环（纯软件方式，无需密码设备）。
     *
     * <p>流程：定义密钥与 IV -> 加密并输出 Base64 密文 -> 解密 ->
     * 比对原文与解密结果，输出测试结论。</p>
     *
     * @param args 命令行参数（本示例未使用）
     * @throws Exception 加解密异常
     */
    public static void main(String[] args) throws Exception {
        byte[] key = DEFAULT_KEY;
        byte[] iv = DEFAULT_IV;
        // 支持命令行传入待加密明文；未传参时使用默认示例值。
        String plainText = (args != null && args.length > 0 && args[0] != null && !args[0].isEmpty())
                ? args[0] : "hello world";

        // 说明：若需改用手册推荐的 JCE 硬件方式（密钥不出设备），
        // 请在确保 swsds.ini 指向的密码设备可达后，将下面两行替换为 encryptByHsm / decryptByHsm。
        // 1. 加密：明文 -> 密文字节 -> Base64 字符串，便于存储或传输。
        byte[] cipherBytes = encrypt(plainText.getBytes("UTF-8"), key, iv);
        String cipherBase64 = java.util.Base64.getEncoder().encodeToString(cipherBytes);
        System.out.println("明文     : " + plainText);
        System.out.println("密文(HEX): " + Hex.toHexString(cipherBytes));
        System.out.println("密文(B64): " + cipherBase64);

        // 2. 解密：Base64 字符串 -> 密文字节 -> 明文字节 -> 明文字符串。
        byte[] decodedCipher = java.util.Base64.getDecoder().decode(cipherBase64);
        byte[] decryptedBytes = decrypt(decodedCipher, key, iv);
        String decryptedText = new String(decryptedBytes, "UTF-8");
        System.out.println("解密结果 : " + decryptedText);

        // 3. 比对原文与解密结果，验证加解密闭环是否正确。
        if (plainText.equals(decryptedText)) {
            System.out.println("加解密测试成功");
        } else {
            System.out.println("加解密测试失败");
        }
    }
}
