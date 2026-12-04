package com.file.utils;

import java.io.File;
import java.util.Set;

import com.zhhr.entity.FileDiscernEntity;

/**
 * 文件解压抽象类
 * @author Administrator
 *
 */
public abstract class FileDecompressUtil {
	
	public abstract Set<FileDiscernEntity> decompress(File f,Set<FileDiscernEntity> results);

}
