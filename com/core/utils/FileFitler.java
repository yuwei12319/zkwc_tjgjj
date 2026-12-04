package com.core.utils;

import java.io.File;
import java.io.FilenameFilter;

public class FileFitler implements FilenameFilter {
	private String filename;
	
	public FileFitler() {
		super();
	}

	public FileFitler(String filename) {
		this.filename = filename;
	}

	@Override
	public boolean accept(File dir, String name) {
		return name.equals(this.filename);
	}

}
