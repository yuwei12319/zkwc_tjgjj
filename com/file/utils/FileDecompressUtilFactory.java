package com.file.utils;

import java.io.File;

public final class FileDecompressUtilFactory {
	
	public static FileDecompressUtil getInstance(File f) {
		String fileName = f.getName().toLowerCase();
		if(fileName.endsWith(".zip")) {
			return new ZipUtil();
		}else if(fileName.endsWith(".tar.gz")) {
			return new TarGzUtil();
		}else if(fileName.endsWith(".tar.xz")) {
			return new TarXzUtil();
		}else if(fileName.endsWith(".tar")) {
			return new TarUtil();
		}else {
			return null;
		}
	}

}
