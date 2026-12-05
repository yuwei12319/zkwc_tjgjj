package com.sansec.demo;

import com.sansec.demo.util.PrintUtil;
import com.sansec.jce.provider.SwxaProvider;
import com.sansec.util.encoders.Hex;

import java.security.MessageDigest;
import java.security.Security;

//摘要运算示例
public class HashDemo {
	public static void main(String[] args) throws Exception {
		/**
		 * 检查是否加载SwxaJCE，如未加载，构造SwxaProvider并加载
		 * Check whether SwxaJCE is loaded. If not, create SwxaProvider and load it
		 */
		if (Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
			Security.addProvider(new SwxaProvider());
		}

		//Hash运算支持的算法：SM3WithoutID/SM3/SHA1/SHA256/SHA384/SHA512
		// the Hash algorithm of operational support: SM3WithoutID/SM3 / SHA1 / SHA256 / SHA384 / SHA512
		String alg="SHA256";

		//定义摘要类对象
		// Define the MessageDigest class object
		MessageDigest messageDigest = MessageDigest.getInstance(alg, SwxaProvider.PROVIDER_NAME);

		//做摘要运算的数据，这里以"helloworld"为例
		// Do digest, here "helloworld" as an example
		String data="helloworld";

		//更新做摘要运算的数据
		// Update the data for the digest operation
		messageDigest.update(data.getBytes());

		//声明一个byte类型的数组，用于存放做完摘要运算以后的数据
		// Declares an array of type byte to store the data after the digest operation
		byte[] out = messageDigest.digest();

		System.out.println("Hash result:"+ Hex.toHexString(out));
	} 
}
