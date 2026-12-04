package com.file.utils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.utils.IOUtils;
import org.apache.log4j.Logger;

import com.zhhr.entity.FileDiscernEntity;

public class TarGzUtil extends FileDecompressUtil {
	private static Logger logger = Logger.getLogger(TarGzUtil.class); 
	@Override
	public Set<FileDiscernEntity> decompress(File f, Set<FileDiscernEntity> results) {
		String destDir =f.getPath().substring(0,f.getPath().lastIndexOf(".") );// f.getParent();
        destDir = destDir.endsWith(File.separator) ? destDir : destDir + File.separator;
        ArchiveInputStream is = null;
        try {
        	is = new ArchiveStreamFactory().createArchiveInputStream("tar", new GZIPInputStream(new BufferedInputStream(new FileInputStream(f))));
            //is = new TarArchiveInputStream(new BufferedInputStream(new FileInputStream(f), 1024));
            TarArchiveEntry entry = null;
            while ((entry = (TarArchiveEntry)is.getNextEntry()) != null) {
            	//logger("=======" + new String(entry.getName().getBytes("utf-8"),"gbk"));
                if (entry.isDirectory()) {//如果是目录，则创建目录
                    File directory = new File(destDir, entry.getName());
                    directory.mkdirs();
                } else {//如果不是目录，则创建文件
                    OutputStream os = null;
                    try {
                    	File newFile = new File(destDir, entry.getName());
                    	if(!newFile.getParentFile().exists()){
                    		newFile.getParentFile().mkdirs();

                        }
                        os = new BufferedOutputStream(new FileOutputStream(newFile), 1024);
                        IOUtils.copy(is, os);
                        os.flush();
                        FileDiscernUtil.fileDiscern(newFile, results);//解压成功，则记录每一个解压后的文件（并且要考虑解压后的文件还是压缩文件，需要二次处理）
                    }catch(FileNotFoundException fe) {
                    	fe.printStackTrace();
                    } finally {
                    	if(os!=null) {
                   		 try {
                   			 os.close();
            				} catch (IOException e) {
            					// TODO Auto-generated catch block
            					e.printStackTrace();
            				}	 
                   	 }
                    }
                }
            }
        } catch(Exception e) {
        	logger.error("异常："+f.getAbsolutePath());
            e.printStackTrace();
            //解压失败，则就此记录
            FileDiscernEntity entity = new FileDiscernEntity();
            entity.setFullPath(f.getAbsolutePath());
            entity.setDiscernResult(FileDiscernResult.DECOMPRESSION_FAILURE.getValue());
            //TODO  失败原因还需要记录，这个怎么记录
            results.add(entity);
        } finally {
        	if(is!=null) {
       		 try {
       			 is.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}	 
       	 }
        }
		return null;
	}
	
	public static void main(String[] args) {
		new TarGzUtil().decompress(new File("d:/doc/test.tar.gz"), null);
	}

}
