package com.sansec.demo;

import com.sansec.jce.provider.SwxaProvider;
import com.sansec.util.encoders.Hex;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.SecureRandom;
import java.security.Security;

//产生随机数示例
public class RandomDemo {
	public static void main(String[] args) throws NoSuchAlgorithmException, NoSuchProviderException, IOException {
		/**
		 * 检查是否加载SwxaJCE，如未加载，构造SwxaProvider并加载
		 * Check whether SwxaJCE is loaded. If not, create SwxaProvider and load it
		 */
		if (Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
			Security.addProvider(new SwxaProvider());
		}

		//可产生任意长度的随机数，在此以1024为例
		// A random number of any length can be generated, for example, 1024
		int randomLength=1024;

		SecureRandom random = SecureRandom.getInstance("RND", SwxaProvider.PROVIDER_NAME);
		byte[] randomData = random.generateSeed(randomLength);
		System.out.println("Random data ：\n"+ Hex.toHexString(randomData));
	}
}
