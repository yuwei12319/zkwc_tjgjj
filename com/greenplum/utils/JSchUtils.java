package com.greenplum.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Properties;
import java.util.StringTokenizer;
import java.util.Vector;

import org.apache.log4j.Logger;

import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.ChannelSftp.LsEntry;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpATTRS;
import com.jcraft.jsch.SftpException;

public class JSchUtils {

	Logger logger = Logger.getLogger(JSchUtils.class);
	private JSch jsch;
	private Session session;
	private ChannelSftp channel;

	public ChannelSftp getChannelSftp() {

		return channel;
	}

	/**
	 * 连接到指定的服务器的Sftp
	 * 
	 * @throws JSchException
	 * 
	 */
	public JSchUtils(final String user, final String passwd, final String host,
			final int port) throws JSchException {
		jsch = new JSch();// 创建JSch对象
		session = jsch.getSession(user, host, port);// 根据用户名、主机ip、端口号获取一个Session对象
		session.setPassword(passwd);// 设置密码
		Properties config = new Properties();
		config.put("StrictHostKeyChecking", "no");
		session.setConfig(config);// 为Session对象设置properties
		session.setTimeout(6000000);// 设置超时
		session.connect();// 通过Session建立连接
		channel = (ChannelSftp) session.openChannel("sftp");
		channel.connect();
	}

	/**
	 * 判断文件夹是否存在
	 * 
	 * @param remoteFile
	 * @return
	 */
	public boolean detectedFileExist(String remoteFile) {
		try {
			SftpATTRS sftpATTRS = channel.lstat(remoteFile);
			if (sftpATTRS.isDir() || sftpATTRS.isReg()) {
				return true;
			} else {
				return false;
			}
		} catch (SftpException e) {
		}
		return false;
	}

	/**
	 * 创建多层文件夹
	 * 
	 * @param path
	 */
	public void mkdirs(String path) {
		StringTokenizer folders = new StringTokenizer(path, "/");

		for (String folder = path.startsWith("/") ? "/" : ""; folders
				.hasMoreElements(); folder = folder + "/") {
			folder = folder + (String) folders.nextElement();
			try {
				channel.cd(folder);
			} catch (SftpException e) {
				try {
					channel.mkdir(folder);
					channel.cd(folder);
				} catch (SftpException e1) {
				}
			}
		}
	}

	/**
	 * 上传单个文件
	 * 
	 * @param src 远程服务器路径
	 * @param dst 本地文件路径
	 * @throws JSchException
	 * @throws SftpException
	 * @throws FileNotFoundException
	 */
	public void upload(String src, String dst) throws JSchException,
			SftpException, FileNotFoundException {
		if (!detectedFileExist(src)) {
			mkdirs(src);
		}
		channel.cd(src);
		File file = new File(dst);
		channel.put(new FileInputStream(file), file.getName());
	}

	/**
	 * 
	 * @param inputStream
	 * @param dst
	 * @param fileName
	 * @throws SftpException
	 */
	public void upload(InputStream inputStream, String dstPath,String fileName)
			throws SftpException {
		if (!detectedFileExist(dstPath)) {
			mkdirs(dstPath);
		}
		channel.cd(dstPath);
		channel.put(inputStream, fileName);
	}

	/**
	 * 删除目录
	 * 
	 * @param remotePath
	 */
	@SuppressWarnings("unchecked")
	public void rm(String remotePath) {
		try {
			SftpATTRS sftpATTRS = channel.lstat(remotePath);
			// 目录
			if (sftpATTRS.isDir()) {
				Vector<LsEntry> vector = channel.ls(remotePath);
				channel.cd(remotePath);
				Iterator<LsEntry> iterator = vector.iterator();
				while (true) {
					while (iterator.hasNext()) {
						LsEntry lsEntry = iterator.next();
						if (lsEntry.getAttrs().isDir()
								&& !lsEntry.getFilename().equals(".")
								&& !lsEntry.getFilename().equals("..")) {
							this.rm(remotePath + lsEntry.getFilename());
						} else if (lsEntry.getAttrs().isReg()) {
							// 删除文件
							channel.cd(remotePath);
							channel.rm(lsEntry.getFilename());
						}
					}
					channel.rmdir(remotePath);
					break;
				}
			} else {
				// 删除文件
				channel.rm(remotePath);
			}
		} catch (SftpException e) {
			e.printStackTrace();
			logger.error("删除文件服务器目录失败：" + remotePath);
		}

	}

	/**
	 * 关闭Sftp的session
	 */
	public void close() {
		if (session != null)
			session.disconnect();
	}



}
