package com.sansec.demo;

import com.sansec.jcajce.provider.symmetric.HsmSecretKeySpec;
import com.sansec.jce.provider.SwxaProvider;
import com.sansec.util.Arrays;
import com.sansec.util.encoders.Base64;
import com.sansec.util.encoders.Hex;

import javax.crypto.*;
import javax.crypto.spec.IvParameterSpec;
import java.security.*;

//对称算法Demo
public class SymmetryDemo {
    public static void main(String[] args) throws Exception {
        /**
         * 检查是否加载SwxaJCE，如未加载，构造SwxaProvider并加载
         * Check whether SwxaJCE is loaded. If not, create SwxaProvider and load it
         */
        if (Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new SwxaProvider());
        }
        externalKeyEncAndDec();
        externalKeyEncAndDec1();
        internalKeyEncAndDec();

        externalKeyWrapAndUnwrap();
        externalKeyWrapAndUnwrap1();
        internalKeyWrapAndUnwrap();
    }

    /**
     * 使用已存在外部对称密钥加密、解密
     * Use an existing external symmetric key for encryption and decryption
     * @throws Exception
     */

    public static void externalKeyEncAndDec() throws Exception {
        //密钥Value，SM4算法密钥长度16字节，AES密钥长度16，24，32字节，3DES密钥长度16，24字节
        // Key Value: The key length of the SM4 algorithms is 16 bytes; the AES key length is 16, 24, 32 bytes; the 3DES key length is 16, 24 bytes
        byte[] keyValue = {0x29,0x71,0x25,0x53,0x3b,0x3b,0x45,0x57,0x1f,0x40,0x42,0x45,0x59,0x7b,0x1b,0x57};

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //构造对称密钥
        // Construct a symmetric key
        SecretKey key = new HsmSecretKeySpec(0,keyValue,keyAlgorithm);

        //加密算法格式：algorithm/mode/padding,
        // algorithm支持SM4、AES、3DES，
        // mode支持ECB、CBC、CFB、OFB、CCM、GCM、CTR等，
        // padding支持PKCS5Padding、NOPadding
        //具体的参见手册
        // Encryption algorithm format: algorithm/mode/padding,
        // algorithm supports SM4, AES, and 3DES.
        // mode Support ECB, CBC, CFB, OFB, CCM, GCM, CTR, etc.
        // padding supports PKCS5Padding and NOPadding
        // Refer to the manual for details
        String algorithm = "AES/CBC/PKCS5Padding";

        // 明文数据
        // plaintext data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 加密
        // Encryption
        byte[] out = encrypt(key,algorithm,dataInput);
        System.out.println("Encrypted result : " + Base64.toBase64String(out));

        // 解密
        // Decrypt
        byte[] decrypted = decrypt(key,algorithm,out);
        System.out.println("Decrypted result : " + Base64.toBase64String(decrypted));

        if(Arrays.areEqual(dataInput,decrypted)){
            System.out.println("Encrypt and Decrypt test success");
        }else{
            System.out.println("Encrypt and Decrypt test failure");
        }
    }
    /**
     * 生成对称密钥加密、解密
     * Generate symmetric key encryption and decryption
     * @throws Exception
     */
    public static void externalKeyEncAndDec1() throws Exception {
        //密钥长度，SM4算法密钥长度128位，AES密钥长度128、192、256，3DES密钥长度128、192位
        // The key length is 128 bits for the SM4 algorithms, 128 bits for the AES key, 192 bits for the AES key, 256 bits for the AES key, and 128 bits for the DES key
        int keyLength = 128;

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //生成外部对称密钥
        // Generate an external symmetric key
        SecretKey key = generateExternalKey(keyAlgorithm,keyLength);

        //加密算法格式：algorithm/mode/padding,
        // algorithm支持SM4、AES、3DES，
        // mode支持ECB、CBC、CFB、OFB、CCM、GCM、CTR等，
        // padding支持PKCS5Padding、NOPadding
        //具体的参见手册
        // Encryption algorithm format: algorithm/mode/padding,
        // algorithm supports SM4, AES, and 3DES.
        // mode Support ECB, CBC, CFB, OFB, CCM, GCM, CTR, etc.
        // padding supports PKCS5Padding and NOPadding
        // Refer to the manual for details
        String algorithm = "AES/CBC/PKCS5Padding";

        // 明文数据
        // plaintext data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 加密
        // Encryption
        byte[] out = encrypt(key,algorithm,dataInput);
        System.out.println("Encrypted result : " + Base64.toBase64String(out));

        // 解密
        // Decrypt
        byte[] decrypted = decrypt(key,algorithm,out);
        System.out.println("Decrypted result : " + Base64.toBase64String(decrypted));

        if(Arrays.areEqual(dataInput,decrypted)){
            System.out.println("Encrypt and Decrypt test success");
        }else{
            System.out.println("Encrypt and Decrypt test failure");
        }
    }


    /**
     * 使用密码设备内对称密钥加密、解密
     * Encrypt and decrypt using symmetric keys in cryptographic devices
     * @throws Exception
     */
    public static void internalKeyEncAndDec() throws Exception {
        //密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
        // Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
        int keyIndex = 2;

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //获取内部密钥对象
        // Get the internal key object
        SecretKey key = getInternalKey(keyAlgorithm,keyIndex);

        //加密算法格式：algorithm/mode/padding,
        // algorithm支持SM4、AES、3DES，
        // mode支持ECB、CBC、CFB、OFB、CCM、GCM、CTR等，
        // padding支持PKCS5Padding、NOPadding
        //具体的参见手册
        // Encryption algorithm format: algorithm/mode/padding,
        // algorithm supports SM4, AES, and 3DES.
        // mode Support ECB, CBC, CFB, OFB, CCM, GCM, CTR, etc.
        // padding supports PKCS5Padding and NOPadding
        // Refer to the manual for details
        String algorithm = "AES/CBC/PKCS5Padding";

        // 明文数据
        // plaintext data
        byte[] dataInput = "hello world".getBytes();
        System.out.println("Plain : " + new String(dataInput));

        // 加密
        // Encryption
        byte[] out = encrypt(key,algorithm,dataInput);
        System.out.println("Encrypted result : " + Base64.toBase64String(out));

        // 解密
        // Decrypt
        byte[] decrypted = decrypt(key,algorithm,out);
        System.out.println("Decrypted result : " + Base64.toBase64String(decrypted));

        if(Arrays.areEqual(dataInput,decrypted)){
            System.out.println("Encrypt and Decrypt test success");
        }else{
            System.out.println("Encrypt and Decrypt test failure");
        }
    }

    /**
     * 使用已存在外部对称密钥wrap、unwrap
     * Use the existing external symmetric keys wrap and unwrap
     * @throws Exception
     */

    public static void externalKeyWrapAndUnwrap1() throws Exception {
        //密钥Value，SM4算法密钥长度16字节，AES密钥长度16，24，32字节，3DES密钥长度16，24字节
        // Key Value: The key length of the SM4 algorithms is 16 bytes; the AES key length is 16, 24, 32 bytes; the 3DES key length is 16, 24 bytes
        byte[] keyValue = {0x29,0x71,0x25,0x53,0x3b,0x3b,0x45,0x57,0x1f,0x40,0x42,0x45,0x59,0x7b,0x1b,0x57};

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //构造对称密钥
        // Construct a symmetric key
        SecretKey key = new HsmSecretKeySpec(0,keyValue,keyAlgorithm);

        //密钥Value，SM4算法密钥长度16字节，AES密钥长度16，24，32字节，3DES密钥长度16，24字节
        // Key Value: The key length of the SM4 algorithms is 16 bytes; the AES key length is 16, 24, 32 bytes; the 3DES key length is 16, 24 bytes
        byte[] toWrappedKeyValue = {0x29,0x71,0x25,0x53,0x3b,0x3b,0x45,0x57,0x1f,0x40,0x42,0x45,0x59,0x7b,0x1b,0x57};

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String toWrappedKeyAlgorithm = "AES";

        //构造对称密钥
        // Construct a symmetric key
        SecretKey toWrappedKey = new HsmSecretKeySpec(0,toWrappedKeyValue,toWrappedKeyAlgorithm);

        //加密算法格式：algorithm/mode/padding,
        // algorithm支持SM4、AES、3DES，
        // mode支持ECB、CBC、CFB、OFB、CCM、GCM、CTR等，
        // padding支持PKCS5Padding、NOPadding
        //具体的参见手册
        // Encryption algorithm format: algorithm/mode/padding,
        // algorithm supports SM4, AES, and 3DES.
        // mode Support ECB, CBC, CFB, OFB, CCM, GCM, CTR, etc.
        // padding supports PKCS5Padding and NOPadding
        // Refer to the manual for details
        String algorithm = "AES/CBC/NoPadding";

        // 打包密钥
        // wrap key
        byte[] out = wrapKey(key,algorithm, toWrappedKey);
        System.out.println("WrappedKey : " + Hex.toHexString(out));

        //解包密钥
        // unwrap key
        Key unwrappedKey = unwrapKey(key,algorithm,out,toWrappedKeyAlgorithm,Cipher.SECRET_KEY);
        System.out.println("UnwrappedKey : " + Base64.toBase64String(key.getEncoded()));

        if(Arrays.areEqual(toWrappedKey.getEncoded(),unwrappedKey.getEncoded())){
            System.out.println("Wrap and Unwrap test success");
        }else{
            System.out.println("Wrap and Unwrap test failure");
        }
    }
    /**
     * 生成对称密钥并加密、解密
     * Generate symmetric keys and encrypt and decrypt them
     * @throws Exception
     */
    public static void externalKeyWrapAndUnwrap() throws Exception {
        //密钥长度，SM4算法密钥长度128位，AES密钥长度128、192、256，3DES密钥长度128、192位
        // The key length is 128 bits for the SM4 algorithms, 128 bits for the AES key, 192 bits for the AES key, 256 bits for the AES key, and 128 bits for the DES key
        int keyLength = 128;

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //生成外部对称密钥
        // Generate an external symmetric key
        SecretKey key = generateExternalKey(keyAlgorithm,keyLength);

        //密钥Value，SM4算法密钥长度16字节，AES密钥长度16，24，32字节，3DES密钥长度16，24字节
        // Key Value: The key length of the SM4 algorithms is 16 bytes; the AES key length is 16, 24, 32 bytes; the 3DES key length is 16, 24 bytes
        byte[] toWrappedKeyValue = {0x29,0x71,0x25,0x53,0x3b,0x3b,0x45,0x57,0x1f,0x40,0x42,0x45,0x59,0x7b,0x1b,0x57};

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String toWrappedKeyAlgorithm = "AES";

        //构造对称密钥
        // Construct a symmetric key
        SecretKey toWrappedKey = new HsmSecretKeySpec(0,toWrappedKeyValue,toWrappedKeyAlgorithm);

        //加密算法格式：algorithm/mode/padding,
        // algorithm支持SM4、AES、3DES，
        // mode支持ECB、CBC、CFB、OFB、CCM、GCM、CTR等，
        // padding支持PKCS5Padding、NOPadding
        //具体的参见手册
        // Encryption algorithm format: algorithm/mode/padding,
        // algorithm supports SM4, AES, and 3DES.
        // mode Support ECB, CBC, CFB, OFB, CCM, GCM, CTR, etc.
        // padding supports PKCS5Padding and NOPadding
        // Refer to the manual for details
        String algorithm = "AES/CBC/NoPadding";

        // 打包密钥
        // wrap key
        byte[] out = wrapKey(key,algorithm, toWrappedKey);
        System.out.println("WrappedKey : " + Hex.toHexString(out));

        //解包密钥
        // unwrap key
        Key unwrappedKey = unwrapKey(key,algorithm,out,toWrappedKeyAlgorithm,Cipher.SECRET_KEY);
        System.out.println("UnwrappedKey : " + Base64.toBase64String(key.getEncoded()));

        if(Arrays.areEqual(toWrappedKey.getEncoded(),unwrappedKey.getEncoded())){
            System.out.println("Wrap and Unwrap test success");
        }else{
            System.out.println("Wrap and Unwrap test failure");
        }
    }


    /**
     * 使用密码设备内对称密钥并wrap、unwrap key
     * Use the symmetric key in the cryptographic device and wrap and unwrap the key
     * @throws Exception
     */
    public static void internalKeyWrapAndUnwrap() throws Exception {
        //密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
        // Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
        int keyIndex = 2;

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm: SM4, AES, and 3DES
        String  keyAlgorithm = "AES";

        //获取内部密钥对象
        // Get the internal key object
        SecretKey key = getInternalKey(keyAlgorithm,keyIndex);


        //密钥Value，SM4算法密钥长度16字节，AES密钥长度16，24，32字节，3DES密钥长度16，24字节
        // Key Value: The key length of the SM4 algorithms is 16 bytes; the AES key length is 16, 24, 32 bytes; the 3DES key length is 16, 24 bytes
        byte[] toWrappedKeyValue = {0x29,0x71,0x25,0x53,0x3b,0x3b,0x45,0x57,0x1f,0x40,0x42,0x45,0x59,0x7b,0x1b,0x57};

        //密钥算法，支持SM4、AES、3DES
        // Key algorithm:  SM4, AES, and 3DES
        String toWrappedKeyAlgorithm = "AES";

        //构造对称密钥
        // Construct a symmetric key
        SecretKey toWrappedKey = new HsmSecretKeySpec(0,toWrappedKeyValue,toWrappedKeyAlgorithm);

        //加密算法格式：algorithm/mode/padding,
        // algorithm支持SM4、AES、3DES，
        // mode支持ECB、CBC、CFB、OFB、CCM、GCM、CTR等，
        // padding支持PKCS5Padding、NOPadding
        //具体的参见手册
        // Encryption algorithm format: algorithm/mode/padding,
        // algorithm supports SM4, AES, and 3DES.
        // mode Support ECB, CBC, CFB, OFB, CCM, GCM, CTR, etc.
        // padding supports PKCS5Padding and NOPadding
        // Refer to the manual for details
        String algorithm = "AES/CBC/NoPadding";

        // 打包密钥
        // wrap key
        byte[] out = wrapKey(key,algorithm, toWrappedKey);
        System.out.println("WrappedKey : " + Hex.toHexString(out));

        //解包密钥
        // unwrap key
        Key unwrappedKey = unwrapKey(key,algorithm,out,toWrappedKeyAlgorithm,Cipher.SECRET_KEY);
        System.out.println("UnwrappedKey : " + Base64.toBase64String(key.getEncoded()));

        if(Arrays.areEqual(toWrappedKey.getEncoded(),unwrappedKey.getEncoded())){
            System.out.println("Wrap and Unwrap test success");
        }else{
            System.out.println("Wrap and Unwrap test failure");
        }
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
     * @throws Exception 出错
     */
    public static SecretKey generateExternalKey(String algorithm, int keyLength) throws Exception {
        // 密钥生成器对象实例化
        // Key generator object instantiation
        KeyGenerator keyGenerator = KeyGenerator.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        // 初始化密钥对生成器、
        // Initializes the key pair generator
        keyGenerator.init(keyLength);

        // 产生称密钥引用
        // Generate a called key reference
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
     * Gets the symmetric key stored in the HSM device
     *
     * @param algorithm 密钥算法
     *                  Key algorithm
     * @param keyIndex  密钥索引、
     *                  Key index
     * @return  对称密钥对象
     *              Symmetric key object
     * @throws Exception 出错
     */
    public static SecretKey getInternalKey(String algorithm, int keyIndex) throws Exception {
        // 密钥生成器对象实例化
        // Key generator object instantiation
        KeyGenerator keyGenerator = KeyGenerator.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        // 初始化密钥对生成器
        //内部密钥的写法:索引号<<16
        //指定的对称密钥索引，在实际应用中，要根据实际进行索引的指定
        //索引的使用前提条件，是设备中已预先产生了指定索引位置的密钥
        // Initializes the key pair generator
        // Internal key: Index number <<16
        // Specifies the symmetric key index. In practice, the index must be specified according to the actual situation
        // The key for the specified index location is generated in advance on the device
        keyGenerator.init(keyIndex << 16);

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
     * 对称加密
     * Symmetric encryption
     *
     * @param key       加密密钥
     *                  Encryption key
     * @param algorithm 加密算法
     *                  Encryption algorithm
     * @param plain     原文
     *                  Original text
     * @return 返回一个Byte类型的数组用于存放加密后的数据
     *          Returns an array of type Byte to store the encrypted data
     * @throws Exception      出错
     */
    public static byte[] encrypt(Key key, String algorithm, byte[] plain) throws Exception {

        //iv 和 aad 为示例数据，请根据实际业务需要替换实际数据
        //iv and aad are examples. Replace the actual data based on actual service requirements
        byte[] iv = Hex.decode("ab5df51f6f05f8a1c3cc17acacacacac");
        byte[] aad = Hex.decode("c7d632bf6da20f1813c2474f26d800c6a503f1135e48f0d2ece4578975f62f19a5eb17e8e5c180badf67d52fa20541e91bb6c9b29883e9f784a715f07e12f13f");

        //3DES算法 iv长度为8字节
        // The length of 3DES algorithm iv is 8 bytes
        if (algorithm.contains("DES")) {
            iv = Hex.decode("ab5df51f6f05f8a1");
        }


        //实例化加密对象
        // Instantiate the cipher object
        Cipher cipher = Cipher.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //根据algorithm的取值进行判断，并执行相应初始化的操作
        // The algorithm is used to determine and initialize the algorithm
        if (algorithm.contains("CBC") ||algorithm.contains("CFB") ||algorithm.contains("OFB") ||algorithm.contains("CTR") ||algorithm.contains("GCM") ||algorithm.contains("CCM")) {

            //CCM模式iv长度为7-13字节
            // The length of CCM mode iv is 7-13 bytes
            if(algorithm.contains("CCM")){
                iv = Hex.decode("ab5df51f6f05f8a1");
            }
            cipher.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(iv));

            //GCM和CCM需要传递AAD参数
            //GCM and CCM need to pass AAD parameters
            if (algorithm.contains("GCM")||algorithm.contains("CCM")) {
                cipher.updateAAD(aad);
            }
        } else {
            cipher.init(Cipher.ENCRYPT_MODE, key);
        }


        // Encrypt to the original text
        byte[] tTemp = cipher.doFinal(plain);

        //返回结果
        // Return the result
        return tTemp;
    }

    /**
     * 对称解密
     * Symmetric decryption
     *
     * @param key 用于解密的私钥对象
     *            用于解密的私钥对象
     * @param algorithm  解密算法
     *                   Decryption algorithm
     * @param encData    待解密的密文
     *                   The ciphertext to be decrypted
     * @return 解密后的结果
     *          The result after decryption
     * @throws Exception
     */
    public static byte[] decrypt(Key key, String algorithm, byte[] encData) throws Exception{

        //iv 和 aad 为示例数据，请根据实际业务需要替换实际数据
        //iv and aad are examples. Replace the actual data based on actual service requirements
        byte[] iv = Hex.decode("ab5df51f6f05f8a1c3cc17acacacacac");
        byte[] aad = Hex.decode("c7d632bf6da20f1813c2474f26d800c6a503f1135e48f0d2ece4578975f62f19a5eb17e8e5c180badf67d52fa20541e91bb6c9b29883e9f784a715f07e12f13f");

        //3DES算法 iv长度为8字节
        // The length of 3DES algorithm iv is 8 bytes
        if (algorithm.contains("DES")) {
            iv = Hex.decode("ab5df51f6f05f8a1");
        }


        //实例化加密对象
        // Instantiate the cipher object
        Cipher cipher = Cipher.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

        //根据algorithm的取值进行判断，并执行相应初始化的操作
        // The algorithm is used to determine and initialize the algorithm
        if (algorithm.contains("CBC") ||algorithm.contains("CFB") ||algorithm.contains("OFB") ||algorithm.contains("CTR") ||algorithm.contains("GCM") ||algorithm.contains("CCM")) {

            //CCM模式iv长度为7-13字节
            // The length of CCM mode iv is 7-13 bytes
            if(algorithm.contains("CCM")){
                iv = Hex.decode("ab5df51f6f05f8a1");
            }
            cipher.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(iv));

            //GCM和CCM需要传递AAD参数
            //GCM and CCM need to pass AAD parameters
            if (algorithm.contains("GCM")||algorithm.contains("CCM")) {
                cipher.updateAAD(aad);
            }
        } else {
            cipher.init(Cipher.DECRYPT_MODE, key);
        }


        // decryption
        byte[] tResult = cipher.doFinal(encData);

        //返回结果
        // Return the result
        return tResult;

    }


    /**
     * 对称算法打包密钥
     * Symmetric algorithm wrapping key
     *
     * @param key           加密密钥
     *                      wrapping key
     * @param cipherAlgorithm   打包密钥算法
     *                          wrapping key algorithm
     * @param toWrapkey       被保护的密钥
     *                        to wrapped key
     * @return
     * @throws Exception
     */
    public static byte[] wrapKey(Key key,String cipherAlgorithm, Key toWrapkey) throws Exception {
        //iv 和 aad 为示例数据，请根据实际业务需要替换实际数据
        //iv and aad are examples. Replace the actual data based on actual service requirements
        byte[] iv = Hex.decode("ab5df51f6f05f8a1c3cc17acacacacac");
        byte[] aad = Hex.decode("c7d632bf6da20f1813c2474f26d800c6a503f1135e48f0d2ece4578975f62f19a5eb17e8e5c180badf67d52fa20541e91bb6c9b29883e9f784a715f07e12f13f");

        //3DES算法 iv长度为8字节
        // The length of 3DES algorithm iv is 8 bytes
        if (cipherAlgorithm.contains("DES")) {
            iv = Hex.decode("ab5df51f6f05f8a1");
        }



        //实例化加密对象
        // Instantiate the cipher object
        Cipher cipher = Cipher.getInstance(cipherAlgorithm, SwxaProvider.PROVIDER_NAME);

        //根据algorithm的取值进行判断，并执行相应初始化的操作
        // The algorithm is used to determine and initialize the algorithm
        if (cipherAlgorithm.contains("CBC") ||cipherAlgorithm.contains("CFB") ||cipherAlgorithm.contains("OFB") ||cipherAlgorithm.contains("CTR") ||cipherAlgorithm.contains("GCM") ||cipherAlgorithm.contains("CCM")) {

            //CCM模式iv长度为7-13字节
            // The length of CCM mode iv is 7-13 bytes
            if(cipherAlgorithm.contains("CCM")){
                iv = Hex.decode("ab5df51f6f05f8a1");
            }
            cipher.init(Cipher.WRAP_MODE, key, new IvParameterSpec(iv));

            //GCM和CCM需要传递AAD参数
            //GCM and CCM need to pass AAD parameters
            if (cipherAlgorithm.contains("GCM")||cipherAlgorithm.contains("CCM")) {
                cipher.updateAAD(aad);
            }
        } else {
            cipher.init(Cipher.WRAP_MODE, key);
        }


        // wrap key
        byte[] tTemp = cipher.wrap(toWrapkey);

        //返回结果
        // Return the result
        return tTemp;
    }

    /**
     * 对称算法解包密钥
     * Symmetric algorithm unwrapping key
     *
     * @param key       解密密钥
     *                  unwrapping key
     * @param cipherAlgorithm   解包密钥算法
     *                          unwrapping algorithm
     * @param wrappedKeyValue    待解包的密钥值
     *                           to be unwrapped key
     * @param wrappedKeyAlgorithm  待解包的密钥算法
     *                             to be unwrapped key algorithm
     * @param wrappedKeyType   待解包的密钥类型，取值Cipher.SECRET_KEY, 取值Cipher.PRIVATE_KEY, or 取值Cipher.PUBLIC_KEY
     *                         to be unwrapped key type,Cipher.SECRET_KEY, 取值Cipher.PRIVATE_KEY, or 取值Cipher.PUBLIC_KEY
     * @return
     * @throws Exception
     */
    public static Key unwrapKey(Key key,String cipherAlgorithm, byte[] wrappedKeyValue,String wrappedKeyAlgorithm,int wrappedKeyType) throws Exception{

        //iv 和 aad 为示例数据，请根据实际业务需要替换实际数据
        //iv and aad are examples. Replace the actual data based on actual service requirements
        byte[] iv = Hex.decode("ab5df51f6f05f8a1c3cc17acacacacac");
        byte[] aad = Hex.decode("c7d632bf6da20f1813c2474f26d800c6a503f1135e48f0d2ece4578975f62f19a5eb17e8e5c180badf67d52fa20541e91bb6c9b29883e9f784a715f07e12f13f");

        //3DES算法 iv长度为8字节
        // The length of 3DES algorithm iv is 8 bytes
        if (cipherAlgorithm.contains("DES")) {
            iv = Hex.decode("ab5df51f6f05f8a1");
        }



        //实例化加密对象
        // Instantiate the cipher object
        Cipher cipher = Cipher.getInstance(cipherAlgorithm, SwxaProvider.PROVIDER_NAME);

        //根据algorithm的取值进行判断，并执行相应初始化的操作
        // The algorithm is used to determine and initialize the algorithm
        if (cipherAlgorithm.contains("CBC") ||cipherAlgorithm.contains("CFB") ||cipherAlgorithm.contains("OFB") ||cipherAlgorithm.contains("CTR") ||cipherAlgorithm.contains("GCM") ||cipherAlgorithm.contains("CCM")) {

            //CCM模式iv长度为7-13字节
            // The length of CCM mode iv is 7-13 bytes
            if(cipherAlgorithm.contains("CCM")){
                iv = Hex.decode("ab5df51f6f05f8a1");
            }
            cipher.init(Cipher.UNWRAP_MODE, key, new IvParameterSpec(iv));

            //GCM和CCM需要传递AAD参数
            //GCM and CCM need to pass AAD parameters
            if (cipherAlgorithm.contains("GCM")||cipherAlgorithm.contains("CCM")) {
                cipher.updateAAD(aad);
            }
        } else {
            cipher.init(Cipher.UNWRAP_MODE, key);
        }

        // unwrap key
        Key unwrappedKey = cipher.unwrap(wrappedKeyValue,wrappedKeyAlgorithm,wrappedKeyType);

        //返回结果
        // Return the result
        return unwrappedKey;

    }

}
