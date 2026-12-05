package com.sansec.demo;

import com.sansec.jce.provider.SwxaProvider;
import com.sansec.util.encoders.Base64;

import java.security.*;

/**
 * DSA签名验签示例
 * DSA signature and verify example
 */

public class DSADemo {

	public static void main(String[] args) throws Exception{

		/**
		 * 检查是否加载SwxaJCE，如未加载，构造SwxaProvider并加载
		 * Check whether SwxaJCE is loaded. If not, create SwxaProvider and load it
		 */

		if (Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
			Security.addProvider(new SwxaProvider());
		}

//		externalKeyPairSignAndVrf();

		internalKeyPairSignAndVrf();

	}

	/**
     * 生成DSA密钥对并签名、验签
	 * Generate the DSA key pair, sign  and verify
	 */
	public static void externalKeyPairSignAndVrf()throws Exception{
		//DSA密钥长度支持1024，2048，3072
		// The DSA key length can be 1024, 2048, or 3072
		int keyLength=3072;

		//生成keyLength长度的DSA密钥对
		// Generate a DSA key pair of keyLength length
		KeyPair keyPair = generateKeyPair(keyLength);

		//DSA支持的签名算法 SHA1WithDSA 、SHA384WithDSA、SHA512WithDSA、SHA224WithDSA、SHA256WithDSA
		// Signature algorithms supported by DSA are SHA1WithDSA, SHA384WithDSA, SHA512WithDSA, SHA224WithDSA, and SHA256WithDSA
		String signatureAlgorithm="SHA256WithDSA";

		// 被签名的数据
		// The signed data
		byte[] dataInput = "hello world".getBytes();
		System.out.println("Plain : " + new String(dataInput));

		// 签名
		// Signature
		PrivateKey privateKey=keyPair.getPrivate();
		byte[] out = sign(privateKey, signatureAlgorithm, dataInput);
		System.out.println("Signature" + Base64.toBase64String(out));

		// 验签
		//Verify signature
		PublicKey publicKey=keyPair.getPublic();
		boolean flag = verify(publicKey, signatureAlgorithm, dataInput, out);
		System.out.println("Verify result : " + flag);
	}

	/**
     * 获取密码设备内DSA密钥对并签名、验签
	 * Obtain the DSA key pair in the HSM device and sign and check the signature
	 * @throws Exception
	 */
	public static void internalKeyPairSignAndVrf()throws Exception{
		//密钥索引，密钥存储在密码设备内位置，最小密钥索引是1，不同的密码设备最大密钥索引不同，一般超过100
		// Key index: The key is stored in the cryptographic device. The minimum key index is 1. The maximum key index varies with different cryptographic devices and generally exceeds 100
		int keyIndex=1;

		//获取keyIndex位置的密钥对，如keyIndex位置的密钥对不存在会抛出异常
		// Obtain the key pair at the keyIndex location. If the key pair at the keyIndex location does not exist, an exception is raised
		KeyPair keyPair = getKeyPair(keyIndex);

		//DSA支持的签名算法 SHA1WithDSA 、SHA384WithDSA、SHA512WithDSA、SHA224WithDSA、SHA256WithDSA
		// Signature algorithms supported by DSA are SHA1WithDSA, SHA384WithDSA, SHA512WithDSA, SHA224WithDSA, and SHA256WithDSA
		String signatureAlgorithm="SHA256WithDSA";

		// 被签名的数据
		// The signed data
		byte[] dataInput = "hello world".getBytes();
		System.out.println("Plain : " + new String(dataInput));

		// 签名
		// Signature
		PrivateKey privateKey=keyPair.getPrivate();
		byte[] out = sign(privateKey, signatureAlgorithm, dataInput);
		System.out.println("Signature" + Base64.toBase64String(out));

		// 验签
		//Verify signature
		PublicKey publicKey=keyPair.getPublic();
		boolean flag = verify(publicKey, signatureAlgorithm, dataInput, out);
		System.out.println("Verify result : " + flag);
	}


	/**
	 * 生成密码设备外DSA密钥对
	 * Generate a DSA key pair outside the password device
	 * @param keyLength	密钥长度, 长度支持1024，2048，3072
	 *                  The key length can be 1024,2048,3072
	 * @return	DSA密钥对
	 * 			DSA key pair
	 */
	public static KeyPair generateKeyPair(int keyLength){

		KeyPair kp = null;
		try {
			//密钥生成器对象实例化
			// Key generator object instantiation
			KeyPairGenerator kpg = KeyPairGenerator.getInstance("DSA", SwxaProvider.PROVIDER_NAME);

			//初始化密钥对生成
			// Initializes key pair generation
			kpg.initialize(keyLength);

			//生成外部密钥
			// Generate an external key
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
	 * 获取密码设备内指定存储位置的DSA密钥对
	 * Gets the DSA key pair for the specified storage location within the HSM device
	 * @param keyIndex	密钥索引
	 *                  Key index
	 * @return
	 */
	public static KeyPair getKeyPair(int keyIndex){
		KeyPair kp = null;
		try {
			//密钥生成器对象实例化
			// Key generator object instantiation
			KeyPairGenerator kpg = KeyPairGenerator.getInstance("DSA", SwxaProvider.PROVIDER_NAME);

			//内部密钥的写法:索引号<<16
			//指定的DSA密钥索引，在实际应用中，要根据实际进行索引的指定
			//索引的使用前提条件，是设备中已预先产生了指定索引位置的密钥
			// Internal key: Index number <<16
			// Specifies the DSA key index. In practice, the index must be specified according to the actual situation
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
		// Returns the key pair object
		return kp;
	}

	/**
	 * DSA算法数据签名
	 * DSA algorithm signature
	 * @param privateKey 用于签名的私钥对象
	 *                   The private key object used for signing
	 * @param algorithm  签名运算的算法
	 *                   Signature arithmetic
	 * @param dataInput  待签名的数据；
	 *                   Data to be signed
	 * @return  out 签名值；
	 * 				Signature value
	 * @throws Exception
	 */
	public static byte[] sign(PrivateKey privateKey,String algorithm,byte[] dataInput) throws Exception{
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
	 *	DSA算法签名验证
	 *	DSA algorithm signature verification
	 * @param publicKey 用于验签的公钥；
	 *                  The public key used for check
	 * @param algorithm 验签算法
	 *                  Verify algorithm
	 * @param toBeSignedData 被签名的数据
	 *                       The signed data
	 * @param signatureValue 签名值
	 *                       Signature value
	 * @return  flag boolean类型的变量 验签成功为true ,失败则为false
	 * 				 boolean variables of type are true on success and false on failure
	 *@throws Exception
	 */
	public static boolean verify(PublicKey publicKey,String algorithm,byte[] toBeSignedData,byte[] signatureValue) throws Exception{
		//实例化Signature对象；第一个参数为：算法标识；第二个参数为JCE提供者名字
		// Instantiate Signature objects; The first parameter is: algorithm identification; The second parameter is the JCE provider name.
		Signature signature = Signature.getInstance(algorithm, SwxaProvider.PROVIDER_NAME);

		//初始化Signature对象
		// Initializes the Signature object
		signature.initVerify(publicKey);

		//更新要签名的数据
		// Update the data
		signature.update(toBeSignedData);

        //返回验签结果
		// Return the visa verification result
		return signature.verify(signatureValue);
	}
}
