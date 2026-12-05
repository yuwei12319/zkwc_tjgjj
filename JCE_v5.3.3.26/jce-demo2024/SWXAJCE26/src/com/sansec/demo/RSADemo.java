package com.sansec.demo;

import com.sansec.jcajce.provider.symmetric.HsmSecretKeySpec;
import com.sansec.jce.provider.SwxaProvider;
import com.sansec.util.Arrays;
import com.sansec.util.encoders.Base64;

import javax.crypto.*;
import java.security.*;

//RSA签名、验签、加密、解密示例
public class RSADemo {

    public static void main(String[] args) throws Exception {

        /**
         * 检查是否加载SwxaJCE，如未加载，构造SwxaProvider并加载
         * Check whether SwxaJCE is loaded. If not, create SwxaProvider and load it
         */
        if (Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new SwxaProvider());
        }

        externalKeyPairSignAndVrf();

        internalKeyPairSignAndVrf();

        externalKeyPairEncAndDec();

        internalKeyPairEncAndDec();

        externalKeyPairWrapAndUnwrap();

        internalKeyPairWrapAndUnwrap();

    }

    /**
     * 生成RSA密钥对并签名、验签
     * Generate an RSA key pair, sign it, and check it
     */
    public static void externalKeyPairSignAndVrf() throws Exception {
        //RSA算法密钥长度支持1024，2048，3072，4096
        // The key length of the RSA algorithm can be 1024,2048,3072,4096
        int keyLength = 2048;

        //生成keyLength长度的RSA密钥对
        // Generate an RSA key pair of keyLength length
        KeyPair keyPair = generateKeyPair(keyLength);

        //PKCS1.5签名算法模式支持："SHA1WithRSA"， "SHA384WithRSA"，"SHA512WithRSA"，"RSA"，"SHA256WithRSA"
        //PSS签名算法模式支持："RAWRSASSA-PSS"，"NONEWITHRSAPSS/SHA1"，"NONEWITHRSAPSS/SHA224"，"NONEWITHRSAPSS/SHA256"，"NONEWITHRSAPSS/SHA384","NONEWITHRSAPSS/SHA512","SHA224WITHRSAANDMGF1","SHA256WITHRSAANDMGF1","SHA384WITHRSAANDMGF1","SHA512WITHRSAANDMGF1"
        //PKCS1.5 Signature algorithm mode: "SHA1WithRSA", "SHA384WithRSA", "SHA512WithRSA", "RSA", "SHA256WithRSA"
        //PSS signature algorithm mode supports: "RAWRSASSA-PSS", "NONEWITHRSAPSS/SHA1", "NONEWITHRSAPSS/SHA224", "NONEWITHRSAPSS/SHA256", "NONEWITHRSAPSS/SHA384","NONEWITHRSAPSS/SHA512","SHA224WITHRSAANDMGF1","SHA256WITHRSAANDMGF1","SHA384WITHRSAANDMGF1","SH A512WITHRSAANDMGF1"
        String signatureAlgorithm = "SHA512WITHRSAANDMGF1";

        // 被签名的数据
        // The signed data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 签名
        // Signature
        PrivateKey privateKey = keyPair.getPrivate();
        byte[] out = sign(privateKey, signatureAlgorithm, dataInput);
        System.out.println("Signature" + Base64.toBase64String(out));

        // 验签
        // Verify signature
        PublicKey publicKey = keyPair.getPublic();
        boolean flag = verify(publicKey, signatureAlgorithm, dataInput, out);
        System.out.println("Verify result : " + flag);
    }

    /**
     * 获取密码设备内RSA密钥对并签名、验签
     * Obtain the RSA key pair in the HSM device, sign it, and verify the signature
     *
     * @throws Exception
     */
    public static void internalKeyPairSignAndVrf() throws Exception {
        //密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
        // Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
        int keyIndex = 1;

        //获取keyIndex位置的密钥对，如keyIndex位置的密钥对不存在会抛出异常
        // Obtain the key pair at the keyIndex location. If the key pair at the keyIndex location does not exist, an exception is raised
        KeyPair keyPair = getKeyPair(keyIndex);

        //PKCS1.5签名算法模式支持："SHA1WithRSA"， "SHA384WithRSA"，"SHA512WithRSA"，"RSA"，"SHA256WithRSA"
        //PSS签名算法模式支持："RAWRSASSA-PSS"，"NONEWITHRSAPSS/SHA1"，"NONEWITHRSAPSS/SHA224"，"NONEWITHRSAPSS/SHA256"，"NONEWITHRSAPSS/SHA384","NONEWITHRSAPSS/SHA512","SHA224WITHRSAANDMGF1","SHA256WITHRSAANDMGF1","SHA384WITHRSAANDMGF1","SHA512WITHRSAANDMGF1"
        //PKCS1.5 Signature algorithm mode: "SHA1WithRSA", "SHA384WithRSA", "SHA512WithRSA", "RSA", "SHA256WithRSA"
        //PSS signature algorithm mode supports: "RAWRSASSA-PSS", "NONEWITHRSAPSS/SHA1", "NONEWITHRSAPSS/SHA224", "NONEWITHRSAPSS/SHA256", "NONEWITHRSAPSS/SHA384","NONEWITHRSAPSS/SHA512","SHA224WITHRSAANDMGF1","SHA256WITHRSAANDMGF1","SHA384WITHRSAANDMGF1","SH A512WITHRSAANDMGF1"
        String signatureAlgorithm = "SHA512WithRSA";

        // 被签名的数据
        // The signed data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 签名
        // Signature
        PrivateKey privateKey = keyPair.getPrivate();
        byte[] out = sign(privateKey, signatureAlgorithm, dataInput);
        System.out.println("Signature" + Base64.toBase64String(out));

        // 验签
        // Verify signature
        PublicKey publicKey = keyPair.getPublic();
        boolean flag = verify(publicKey, signatureAlgorithm, dataInput, out);
        System.out.println("Verify result : " + flag);
    }

    /**
     * 生成RSA密钥对并签名、验签
     * Generate an RSA key pair, sign  and Verify
     */
    public static void externalKeyPairEncAndDec() throws Exception {
        //RSA算法密钥长度支持1024，2048，3072，4096
        // The key length of the RSA algorithm can be 1024,2048,3072,4096
        int keyLength = 2048;

        //生成keyLength长度的RSA密钥对
        // Generate a RSA key pair of keyLength length
        KeyPair keyPair = generateKeyPair(keyLength);

        //加密算法模式支持：RSA/NONE/PKCS1Padding、RSA/NONE/OAEPWithSHA256AndMGF1Padding
        // encryption algorithm model support: RSA/NONE/PKCS1Padding, RSA/NONE/OAEPWithSHA256AndMGF1Padding
        String cipherAlgorithm = "RSA/NONE/PKCS1Padding";

        // 原文数据
        // Original data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 加密
        // Encryption
        PublicKey publicKey = keyPair.getPublic();

        byte[] out = encrypt(publicKey, dataInput, cipherAlgorithm);
        System.out.println("EncryptedData : " + Base64.toBase64String(out));

        // 解密
        // Decrypt
        PrivateKey privateKey = keyPair.getPrivate();
        byte[] decrypted = decrypt(privateKey, out, cipherAlgorithm);
        System.out.println("DecryptedData : " + new String(decrypted));

        if (Arrays.areEqual(decrypted, dataInput)) {
            System.out.println("Encrypt and Decrypt test success");
        } else {
            System.out.println("Encrypt and Decrypt test failure");
        }
    }

    /**
     * 获取密码设备内RSA密钥对并加密、解密
     * Obtain the RSA key pair in the HSM device and encrypt and decrypt it
     *
     * @throws Exception
     */
    public static void internalKeyPairEncAndDec() throws Exception {
        //密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
        // Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
        int keyIndex = 1;

        //获取keyIndex位置的密钥对，如keyIndex位置的密钥对不存在会抛出异常
        // Obtain the key pair at the keyIndex location. If the key pair at the keyIndex location does not exist, an exception is raised
        KeyPair keyPair = getKeyPair(keyIndex);

        //加密算法模式支持：RSA/NONE/PKCS1Padding、RSA/NONE/OAEPWithSHA256AndMGF1Padding
        // encryption algorithm model support: RSA/NONE/PKCS1Padding, RSA/NONE/OAEPWithSHA256AndMGF1Padding
        String cipherAlgorithm = "RSA/NONE/OAEPWithSHA256AndMGF1Padding";

        // 原文数据
        // Original data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 加密
        // Encryption
        PublicKey publicKey = keyPair.getPublic();

        byte[] out = encrypt(publicKey, dataInput, cipherAlgorithm);
        System.out.println("EncryptedData : " + Base64.toBase64String(out));

        // 解密
        // Decrypt
        PrivateKey privateKey = keyPair.getPrivate();
        byte[] decrypted = decrypt(privateKey, out, cipherAlgorithm);
        System.out.println("DecryptedData : " + new String(decrypted));

        if (Arrays.areEqual(decrypted, dataInput)) {
            System.out.println("Encrypt and Decrypt test success");
        } else {
            System.out.println("Encrypt and Decrypt test failure");
        }
    }



    /**
     * 生成RSA密钥对并打包密钥和解包密钥
     * Generate an RSA key pair and package the key and unpack the key
     */
    public static void externalKeyPairWrapAndUnwrap() throws Exception {
        //RSA算法密钥长度支持1024、2048、3072、4096
        // The key length of the RSA algorithm can be 1024, 2048, 3072, or 4096
        int keyLength = 2048;

        //生成keyLength长度的RSA密钥对
        // Generate an RSA key pair of keyLength length
        KeyPair keyPair = generateKeyPair(keyLength);

        //加密算法模式支持：RSA/NONE/PKCS1Padding、RSA/NONE/OAEPWithSHA256AndMGF1Padding
        // encryption algorithm model support: RSA/NONE/PKCS1Padding, RSA/NONE/OAEPWithSHA256AndMGF1Padding
        String cipherAlgorithm = "RSA/NONE/PKCS1Padding";

        //生成被保护的密钥，以AES对称密钥为例
        // Generate the wrapped key. The AES symmetric key is used as an example
        byte[] secretKeyValue = {0x29, 0x71, 0x25, 0x53, 0x3b, 0x3b, 0x45, 0x57, 0x1f, 0x40, 0x42, 0x45, 0x59, 0x7b, 0x1b, 0x57};
        String secretKeyAlgorithm = "SM4";
        SecretKey secretKey = new HsmSecretKeySpec(0, secretKeyValue, secretKeyAlgorithm);

        // 被打包的密钥
        // The wrapped key
        System.out.println("KeyValue : " + Base64.toBase64String(secretKey.getEncoded()));

        // 打包密钥
        // wrap key
        PublicKey publicKey = keyPair.getPublic();
        byte[] out = wrapKey(publicKey, cipherAlgorithm, secretKey);
        System.out.println("WrappedKey : " + Base64.toBase64String(out));

        //解包密钥
        //unwrap key
        PrivateKey privateKey = keyPair.getPrivate();
        Key key = unwrapKey(privateKey, cipherAlgorithm, out, secretKeyAlgorithm, Cipher.SECRET_KEY);
        System.out.println("UnwrappedKey : " + Base64.toBase64String(key.getEncoded()));

        if (Arrays.areEqual(key.getEncoded(), secretKey.getEncoded())) {
            System.out.println("Wrap and Unwrap test success");
        } else {
            System.out.println("Wrap and Unwrap test failure");
        }
    }

    /**
     * 获取密码设备内RSA密钥对并打包密钥和解包密钥
     *
     * @throws Exception
     */
    public static void internalKeyPairWrapAndUnwrap() throws Exception {
        //密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
        // Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
        int keyIndex = 1;

        //获取keyIndex位置的密钥对，如keyIndex位置的密钥对不存在会抛出异常
        // Obtain the key pair at the keyIndex location. If the key pair at the keyIndex location does not exist, an exception is raised
        KeyPair keyPair = getKeyPair(keyIndex);

        //加密算法模式支持：RSA/NONE/PKCS1Padding、RSA/NONE/OAEPWithSHA256AndMGF1Padding
        // encryption algorithm model support: RSA/NONE/PKCS1Padding, RSA/NONE/OAEPWithSHA256AndMGF1Padding
        String cipherAlgorithm = "RSA/NONE/PKCS1Padding";

        //生成被保护的密钥，以AES对称密钥为例
        // Generate the wrapped key. The AES symmetric key is used as an example
        byte[] secretKeyValue = {0x29, 0x71, 0x25, 0x53, 0x3b, 0x3b, 0x45, 0x57, 0x1f, 0x40, 0x42, 0x45, 0x59, 0x7b, 0x1b, 0x57};
        String secretKeyAlgorithm = "SM4";
        SecretKey secretKey = new HsmSecretKeySpec(0, secretKeyValue, secretKeyAlgorithm);

        // 被打包的密钥
        // The wrapped key
        System.out.println("KeyValue : " + Base64.toBase64String(secretKey.getEncoded()));

        // 打包密钥
        // wrap key
        PublicKey publicKey = keyPair.getPublic();
        byte[] out = wrapKey(publicKey, cipherAlgorithm, secretKey);
        System.out.println("WrappedKey : " + Base64.toBase64String(out));

        //解包密钥
        //unwrap key
        PrivateKey privateKey = keyPair.getPrivate();
        Key key = unwrapKey(privateKey, cipherAlgorithm, out, secretKeyAlgorithm, Cipher.SECRET_KEY);
        System.out.println("UnwrappedKey : " + Base64.toBase64String(key.getEncoded()));

        if (Arrays.areEqual(key.getEncoded(), secretKey.getEncoded())) {
            System.out.println("Wrap and Unwrap test success");
        } else {
            System.out.println("Wrap and Unwrap test failure");
        }
    }

    /**
     * 生成密码设备外RSA密钥对
     * Generate an external RSA key pair
     *
     * @param keyLength 密钥长度
     *                  Key length
     * @return RSA密钥对
     * RSA key pair
     */
    public static KeyPair generateKeyPair(int keyLength) {

        KeyPair kp = null;
        try {
            //密钥生成器对象实例化
            // Key generator object instantiation
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", SwxaProvider.PROVIDER_NAME);

            //初始化密钥对生成
            // Initializes key pair generation
            kpg.initialize(keyLength);

            //生成外部密钥
            // Generate a key pair
            kp = kpg.genKeyPair();

            //判断密钥是否生成成功
            // Check whether the key is successfully generated
            if (kp == null) {
                System.out.println("Failed to generate key pair");
            } else {
                System.out.println("Successfully generated key pair");
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        //返回密钥对对象
        // Returns the key pair object
        return kp;
    }

    /**
     * 获取密码设备内指定存储位置的RSA密钥对
     * Gets the RSA key pair for the specified storage location in the HSM device
     *
     * @param keyIndex 密钥存储位置
     * @return
     */
    public static KeyPair getKeyPair(int keyIndex) {
        KeyPair kp = null;
        try {
            //密钥生成器对象实例化
            // Key generator object instantiation
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", SwxaProvider.PROVIDER_NAME);

            //内部密钥的写法:索引号<<16
            //指定的RSA密钥索引，在实际应用中，要根据实际进行索引的指定
            //索引的使用前提条件，是设备中已预先产生了指定索引位置的密钥
            // Internal key: Index number <<16
            // Specifies the RSA key index. In actual applications, the index must be specified according to the actual situation
            // The key for the specified index location is generated in advance on the device
            kpg.initialize(keyIndex << 16);

            //获取密钥对
            // Obtain the key pair
            kp = kpg.genKeyPair();

            //判断密钥是否生成成功
            // Check whether the key is successfully generated
            if (kp == null) {
                System.out.println("Failed to get key pair from HSM");
            } else {
                System.out.println("Successfully get key pair from HSM");
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        //返回密钥对对象
        // Returns the key pair object
        return kp;
    }

    /**
     * RSA算法数据签名
     * RSA algorithm data signature
     *
     * @param privateKey 用于签名的私钥对象
     *                   The private key object used for signing
     * @param algorithm  签名运算的算法
     *                   Signature arithmetic
     * @param dataInput  待签名的数据；
     *                   Data to be signed
     * @return out 签名值；
     * signature value
     * @throws Exception
     */
    public static byte[] sign(PrivateKey privateKey, String algorithm, byte[] dataInput) throws Exception {
        //实例化Signature对象；第一个参数为：算法标识；第二个参数为JCE提供者名字
        // Instantiate Signature objects; The first parameter is: algorithm identification; The second parameter is the JCE provider name
        Signature signature = Signature.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //初始化Signature对象
        // Initializes the Signature object
        signature.initSign(privateKey);

        //更新要签名的数据
        // Update the data to be signed
        signature.update(dataInput);

        //签名计算
        // Signature calculation
        return signature.sign();
    }


    /**
     * RSA算法签名验证
     * RSA algorithm signature verification
     *
     * @param publicKey      用于验签的公钥；
     *                       The public key used for verify
     * @param algorithm      验签算法
     *                       verify algorithm
     * @param toBeSignedData 被签名的数据
     *                       The signed data
     * @param signatureValue 签名值
     *                       Signature value
     * @return flag boolean类型的变量 验签成功为true ,失败则为false
     * boolean variables of type are true on success and false on failure
     * @throws Exception
     */
    public static boolean verify(PublicKey publicKey, String algorithm, byte[] toBeSignedData, byte[] signatureValue) throws Exception {
        //实例化Signature对象；第一个参数为：算法标识；第二个参数为JCE提供者名字
        // Instantiate Signature objects; The first parameter is: algorithm identification; The second parameter is the JCE provider name
        Signature signature = Signature.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //初始化Signature对象
        // Initializes the Signature object
        signature.initVerify(publicKey);

        //更新要签名的数据
        // Update the data to be signed
        signature.update(toBeSignedData);

        //返回验签结果
        // Return the verification result
        return signature.verify(signatureValue);
    }

    /**
     * RSA算法加密
     * RSA algorithm encryption
     *
     * @param publicKey 用于加密运算的公钥对象
     *                  A public key object used for cryptographic operations
     * @param plain     原文
     *                  Original text
     * @param algorithm RSA算法加解密的模式
     *                  RSA algorithm encryption and decryption mode
     * @return 返回一个Byte类型的数组用于存放加密后的数据
     * Returns an array of type Byte to store the encrypted data
     * @throws Exception
     */
    public static byte[] encrypt(PublicKey publicKey, byte[] plain, String algorithm) throws Exception {

        // 定义加密Cipher类对象
        // Define the Cipher class object
        Cipher cipher = Cipher.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //初始化Cipher对象 进行公钥加密
        // Initializes the Cipher object for public-key encryption
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);

        // 加密 传进原文
        // Encrypt to the original text
        byte[] tTemp = cipher.doFinal(plain);

        //返回加密结果
        // Returns the encryption result
        return tTemp;
    }

    /**
     * RSA算法解密
     * RSA decryption
     *
     * @param privateKey 用于解密的私钥对象
     *                   The private key object used for decryption
     * @param encData    待解密的密文
     *                   The ciphertext to be decrypted
     * @param algorithm  RSA解密所用的模式
     *                   The algorithm used for RSA decryption
     * @return 解密后的结果
     * The result after decryption
     * @throws Exception
     */
    public static byte[] decrypt(PrivateKey privateKey, byte[] encData, String algorithm) throws Exception {

        // 定义解密的Cipher对象
        // Define the Cipher class object
        Cipher cipher = Cipher.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //初始化Cipher对象
        // Initializes the Cipher object
        cipher.init(Cipher.DECRYPT_MODE, privateKey);

        //调用解密方法
        // Call the decryption function
        byte[] tResult = cipher.doFinal(encData);

        //返回解密结果
        // Return the decryption result
        return tResult;

    }

    /**
     * RSA算法打包密钥
     * The RSA algorithm wrap the key
     *
     * @param publicKey       用于加密运算的公钥对象
     *                        A public key object used for cryptographic operations
     * @param cipherAlgorithm 打包密钥算法
     *                        wrap key algorithm
     * @param key             被保护的密钥
     *                        the wrapped key
     * @return 返回一个Byte类型的数组用于存放加密后的数据
     *          Returns an array of type Byte to store the wrapped key
     * @throws  Exception
     */
    public static byte[] wrapKey(PublicKey publicKey, String cipherAlgorithm, Key key) throws NoSuchAlgorithmException, NoSuchProviderException, NoSuchPaddingException, IllegalBlockSizeException, InvalidKeyException {

        //  定义wrapkey Cipher对象
        // Define the wrapkey Cipher object
        Cipher cipher = Cipher.getInstance(cipherAlgorithm, SwxaProvider.PROVIDER_NAME);

        //初始化Cipher对象 进行wrapkey
        // Initializes the Cipher object for wrapkey
        cipher.init(Cipher.WRAP_MODE, publicKey);

        // 保护密钥
        //wrap key
        byte[] tTemp = cipher.wrap(key);

        //返回结果
        // Return the result
        return tTemp;
    }

    /**
     * RSA算法解包密钥
     * The RSA algorithm unwrap the key
     *
     * @param privateKey          用于unwrap的私钥对象
     *                            Private key object for unwrap
     * @param cipherAlgorithm     unwrap密钥算法
     *                            unwrap key algorithm
     * @param wrappedKeyValue     RSA算法保护的密钥
     *                            wrapped key value
     * @param wrappedKeyAlgorithm 被保护密钥的算法
     *                            wrapped key algorithm
     * @param wrappedKeyType      被保护密钥的类型，取值Cipher.SECRET_KEY, 取值Cipher.PRIVATE_KEY, or 取值Cipher.PUBLIC_KEY
     *                            wrapped key type, Cipher.SECRET_KEY, 取值Cipher.PRIVATE_KEY, or 取值Cipher.PUBLIC_KEY
     * @return unwrapped key
     * @throws Exception
     */
    public static Key unwrapKey(PrivateKey privateKey, String cipherAlgorithm, byte[] wrappedKeyValue, String wrappedKeyAlgorithm, int wrappedKeyType) throws Exception{

        //  定义unwrapkey Cipher对象
        Cipher cipher = Cipher.getInstance(cipherAlgorithm, SwxaProvider.PROVIDER_NAME);

        // 初始化Cipher类对象
        // Initializes the Cipher object for unwrapkey
        cipher.init(Cipher.UNWRAP_MODE, privateKey);

        // unwrap密钥
        //unwrap key
        Key key = cipher.unwrap(wrappedKeyValue, wrappedKeyAlgorithm, wrappedKeyType);

        //返回结果
        // Return the result
        return key;

    }
}
