package com.mongodb.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import org.apache.log4j.Logger;

public class ShellExecutorUtils {
	private static Logger logger = Logger.getLogger(ShellExecutorUtils.class);

	// 本地执行方法
	public static void execLocal(String cmd) {
		try {
			Process proc = Runtime.getRuntime().exec(cmd);
			StreamGobbler errorGobbler = new StreamGobbler(proc.getErrorStream(), "ERROR");
			StreamGobbler outputGobbler = new StreamGobbler(proc.getInputStream(), "OUTPUT");
			errorGobbler.start();
			outputGobbler.start();
			int exitVal = proc.waitFor();
			logger.info("ExitValue: " + exitVal);
		} catch (Exception e) {
			e.printStackTrace();
		}

	}
}

class StreamGobbler extends Thread {
	private static Logger logger = Logger.getLogger(StreamGobbler.class);
	InputStream is = null;
	String type = null;

	StreamGobbler(InputStream is, String type) {
		this.is = is;
		this.type = type;
	}

	public void run() {
		try {
			InputStreamReader isr = new InputStreamReader(is);
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			while ((line = br.readLine()) != null)
				logger.info(line);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}