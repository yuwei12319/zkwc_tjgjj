package com.sansec.demo;

import com.sansec.jce.provider.SwxaProvider;

import java.security.Security;

public class Main {

	//必须执行操作：加载SwxaJCE
	// Must: Load SwxaJCE
	//JAVA支持静态和动态加载SwxaJCE的方式，二者选其一即可。
	//JAVA supports either static or dynamic loading of SwxaJCE.

	//方式1、静态加载
	// Method 1: Static loading
	//该方式是通过修改JAVA_HOME\jre\lib\security目录下的java.security文件实现，在providers列表下面增加一行security.provider.n=com.sansec.jce.provider.SwxaProvider,n从1开始，1是最优先,建议放到最后一个
	// Modify the java.security file in the JAVA_HOME\jre\lib\security directory. . Add one line below the will list the security provider. N = com. Sansec.. Jce provider. SwxaProvider, n starting from 1, 1 is the top priority, Suggestions on the last one

	//方式2、动态加载，是通过代码实现，示例代码如下
	// Method 2, dynamic loading, is implemented by code, the example code is as follows
	public static void main(String[] args) throws Exception {
		//动态加载SwxaJCE
		// Load SwxaJCE dynamically
		if(Security.getProvider(SwxaProvider.PROVIDER_NAME) == null) {
			Security.addProvider(new SwxaProvider());
		}

		/**
		 * RSA算法demo
		 * RSA algorithm demo
		 */
		RSADemo.main(null);

		/**
		 * SM2算法demo
		 * SM2 algorithm demo
		 */
		SM2Demo.main(null);

		/**
		 * ECDSA算法demo
		 * ECDSA algorithm demo
		 */
		ECDSADemo.main(null);

		/**
		 * DSA算法demo
		 * DSA algorithm demo
		 */
		DSADemo.main(null);

		/**
		 * Hash算法demo
		 * Hash demo
		 */
		HashDemo.main(null);

		/**
		 * HMAC算法demo
		 * HMAC demo
		 */
		HMACDemo.main(null);

		/**
		 * Random算法demo
		 * Random demo
		 */
		RandomDemo.main(null);

		/**
		 * 对称算法demo
		 * Symmetry algorithm demo
		 */
		SymmetryDemo.main(null);
	}

}
