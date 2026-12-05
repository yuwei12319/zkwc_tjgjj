package com.sansec.demo;

import com.sansec.jcajce.provider.symmetric.HsmSecretKeySpec;
import com.sansec.jce.provider.SwxaProvider;
import com.sansec.util.encoders.Base64;

import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import java.security.Security;

//HMAC示例
//HMAC example
public class HMACDemo {
    public static void main(String[] args) throws Exception {
        /**
         * 检查是否加载SwxaJCE，如未加载，构造SwxaProvider并加载
         * Check whether SwxaJCE is loaded. If not, create SwxaProvider and load it
         */
        if (Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new SwxaProvider());
        }
        externalKeyMac();
        externalKeyMac1();
        internalKeyMac();
    }

    /**
     * 使用已存在外部对称密钥计算MAC
     * Computes MAC using existing external symmetric keys
     * @throws Exception
     */

    public static void externalKeyMac1() throws Exception {
        //密钥Value，SM4算法密钥长度16字节，AES密钥长度16，24，32字节，3DES密钥长度16，24字节
        // Key Value: The key length of the SM4 algorithms is 16 bytes; the AES key length is 16, 24, 32 bytes; the 3DES key length is 16, 24 bytes
        byte[] keyValue = {0x29,0x71,0x25,0x53,0x3b,0x3b,0x45,0x57,0x1f,0x40,0x42,0x45,0x59,0x7b,0x1b,0x57};

        //密钥算法，SM4、AES、3DES
        //The key algorithm can be SM4, AES, or 3DES
        String  keyAlgorithm = "AES";

        //构造对称密钥
        // Construct a symmetric key
        SecretKey key = new HsmSecretKeySpec(0,keyValue,keyAlgorithm);

        //HMAC算法支持：HMACSM3/HMACSHA1/HMACSHA224/HMACSHA256/HMACSHA384/HMACSHA512
        // HMAC algorithm support: HMACSM3 / HMACSHA1 HMACSHA224 / HMACSHA256 / HMACSHA384 / HMACSHA512
        String algorithm = "HMACSHA256";

        // 明文数据
        // plaintext data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 计算MAC
        // Calculate MAC
        byte[] out = mac(key,algorithm,dataInput);
        System.out.println("Mac result : " + Base64.toBase64String(out));
    }
    /**
     * 生成对称密钥并计算MAC
     * Generate symmetric keys and compute MAC
     * @throws Exception
     */

    public static void externalKeyMac() throws Exception {
        //密钥长度，SM4算法密钥长度128位，AES密钥长度128、192、256，3DES密钥长度128、192位
        // The key length is 128 bits for the SM4 algorithms, 128 bits for the AES key, 192 bits for the AES key, 256 bits for the AES key, and 128 bits for the DES key
        int keyLength = 128;

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //生成外部对称密钥
        // Generate an external symmetric key
        SecretKey key = generateExternalKey(keyAlgorithm,keyLength);

        //HMAC算法支持：HMACSM3/HMACSHA1/HMACSHA224/HMACSHA256/HMACSHA384/HMACSHA512
        // HMAC algorithm support: HMACSM3 / HMACSHA1 HMACSHA224 / HMACSHA256 / HMACSHA384 / HMACSHA512
        String algorithm = "HMACSHA256";

        // 明文数据
        // plaintext data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 计算MAC
        // Calculate MAC
        byte[] out = mac(key,algorithm,dataInput);
        System.out.println("Mac result : " + Base64.toBase64String(out));
    }


    /**
     * 使用密码设备内对称密钥计算MAC
     * Computes MAC using symmetric keys within cryptographic devices
     * @throws Exception
     */
    public static void internalKeyMac() throws Exception {
        //密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
        // Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
        int keyIndex = 2;

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //获取密码设备内对称密钥
        // Obtain the symmetric key in the password device
        SecretKey key = getInternalKey(keyAlgorithm,keyIndex);

        //HMAC算法支持：HMACSM3/HMACSHA1/HMACSHA224/HMACSHA256/HMACSHA384/HMACSHA512
        // HMAC algorithm support: HMACSM3 / HMACSHA1 HMACSHA224 / HMACSHA256 / HMACSHA384 / HMACSHA512
        String algorithm = "HMACSHA256";

        // 明文数据
        // plaintext data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 计算MAC
        // Calculate MAC
        byte[] out = mac(key,algorithm,dataInput);
        System.out.println("Mac result : " + Base64.toBase64String(out));
    }

    /**
     * 产生指定长度和算法的对称密钥
     * Generates a symmetric key of the specified length and algorithm
     *
     * @param algorithm 密钥算法
     *                  Key algorithm
     * @param keyLength  密钥长度
     *                   Key length
     * @return  对称密钥对象
     *          Symmetric key object
     * @throws Exception
     */
    public static SecretKey generateExternalKey(String algorithm, int keyLength) throws Exception {
        // 密钥生成器对象实例化
        // Key generator object instantiation
        KeyGenerator keyGenerator = KeyGenerator.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        // 初始化密钥对生成器
        // Initializes the key pair generator
        keyGenerator.init(keyLength);

        // 获取内部对称密钥引用
        // Get the internal symmetric key
        SecretKey key = keyGenerator.generateKey();

        //判断是否成功
        // Check whether it is successful
        if (key == null) {
            System.out.println("Failed to get key pair from HSM");
        } else {
            System.out.println("Successfully get key pair from HSM");
        }

        return key;
    }
    /**
     * 获取密码设备内存储的对称密钥
     * Gets the symmetric key stored in the cryptographic device
     *
     * @param algorithm 密钥算法
     *                  Key algorithm
     * @param keyIndex  密钥索引
     *                  Key index
     * @return  对称密钥对象
     *          Symmetric key object
     * @throws Exception
     */
    public static SecretKey getInternalKey(String algorithm, int keyIndex) throws Exception {
        // 密钥生成器对象实例化
        // Key generator object instantiation
        KeyGenerator keyGenerator = KeyGenerator.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        // 初始化密钥对生成器
        // Initializes the key pair generator
        //内部密钥的写法:索引号<<16
        // Internal key: Index number <<16
        //指定的对称密钥索引，在实际应用中，要根据实际进行索引的指定
        // Specifies the symmetric key index. In practice, the index must be specified according to the actual situation
        //索引的使用前提条件，是设备中已预先产生了指定索引位置的密钥
        // The key for the specified index location is generated in advance on the device
        keyGenerator.init(keyIndex << 16);

        // 获取内部对称密钥
        // Get the internal symmetric key
        SecretKey key = keyGenerator.generateKey();

        //判断是否成功
        // Check whether it is successful
        if (key == null) {
            System.out.println("Failed to get key pair from HSM");
        } else {
            System.out.println("Successfully get key pair from HSM");
        }

        return key;
    }

    /**
     * Mac计算
     *
     * @param secretKey 参与Mac计算的对称密钥
     * @param algorithm Mac算法
     * @param plain     明文数据
     * @return byte[]       mac结果
     * @throws Exception 出错
     */
    public static byte[] mac(SecretKey secretKey, String algorithm, byte[] plain) throws Exception {
        //实例化mac对象
        // Instantiate the mac object
        Mac mac = Mac.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //初始化mac对象
        // Initializes the mac object
        mac.init(secretKey);

        //更新明文数据
        // Update the plaintext data
        mac.update(plain);

        //声明一个byte数组，存放mac计算的结果
        // Declares a byte array that holds the results of mac calculations
        byte[] rawHmac = mac.doFinal();

        //返回Mac结果
        // Return Mac result
        return rawHmac;
    }

}
