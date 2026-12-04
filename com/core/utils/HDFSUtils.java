package com.core.utils;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.log4j.Logger;

import com.zhhr.util.ParamUtil;

public class HDFSUtils {
	private static Logger logger = Logger.getLogger(HDFSUtils.class);

	public static Configuration getConfiguration1() {
		Configuration conf = new Configuration();

		return conf;
	}

	public static Configuration getConfiguration(String ha) {
		Configuration conf = new Configuration();
		// 配置高可用性
		if ("".equalsIgnoreCase(ha)) {
			/*
			 * Configuration conf = new Configuration(); //设置配置相关的信息，分别对应hdfs-site.xml
			 * core-site.xml //Advanced core-site conf.set("fs.defaultFS",
			 * "hdfs://mycluster"); //Custom hdfs-site conf.set("dfs.nameservices",
			 * "mycluster"); conf.set("dfs.ha.namenodes.mycluster", "nn1,nn2");
			 * conf.set("dfs.namenode.rpc-address.mycluster.nn1", "master.hdp:8020");
			 * conf.set("dfs.namenode.rpc-address.mycluster.nn2", "slave1.hdp:8021");
			 * conf.set("dfs.client.failover.proxy.provider.mycluster",
			 * "org.apache.hadoop.hdfs.server.namenode.ha.ConfiguredFailoverProxyProvider");
			 * //FileSystem fs = FileSystem.get(conf); FileSystem fs = FileSystem.get(new
			 * URI("hdfs://mycluster"), conf,"hadoop");
			 */
			String[] attributes=ha.split("\r\n");
			for(String attribute:attributes ) {
				String [] confs=attribute.split("=");
				conf.set(confs[0], confs[1]);
			}
		}
		// 配置kerberos
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_KERBEROS"))) {
			conf.set("hadoop.security.authentication", "kerberos");
			String path = ParamUtil.getParamValue("HIVE_KERBEROS_PATH");
			System.setProperty("java.security.krb5.conf", path + "krb5.conf");
			UserGroupInformation.setConfiguration(conf);
			try {
				UserGroupInformation.loginUserFromKeytab(ParamUtil.getParamValue("HIVE_KERBEROS_LOGINUSER"),
						path + "hive.service.keytab");
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return conf;
	}

	public static List<String> listAll(String dir,String ha) throws IOException {
		if (org.apache.commons.lang3.StringUtils.isBlank(dir)) {
			return new ArrayList<String>();
		}
		Configuration conf = getConfiguration(ha);
		FileSystem fs = FileSystem.get(URI.create(dir), conf);
		FileStatus[] stats = fs.listStatus(new Path(dir));
		List<String> names = new ArrayList<String>();
		for (int i = 0; i < stats.length; ++i) {
			if (stats[i].isFile()) {
				// regular file
				names.add(stats[i].getPath().toString());
				System.out.println("FILE-->" + stats[i].getPath().toString());
			} else if (stats[i].isDirectory()) {
				// dir
				names.add(stats[i].getPath().toString());
				System.out.println("Directory-->" + stats[i].getPath().toString());
			} else if (stats[i].isSymlink()) {
				// is s symlink in linux
				names.add(stats[i].getPath().toString());
				System.out.println("isSymlink--->" + stats[i].getPath().toString());
			}
		}

		fs.close();
		return names;
	}

	public static List<String> listFiles(String dbUser, String hdfsPath, String fileHeader, String fileSuffix,String ha)
			throws IOException, InterruptedException {

		/*
		 * if (org.apache.commons.lang3.StringUtils.isBlank(filePath)) { return new
		 * ArrayList<String>(); }
		 */
		Configuration conf = getConfiguration(ha);
		FileSystem fs = FileSystem.get(URI.create(hdfsPath), conf, dbUser);
		FileStatus[] stats = fs.listStatus(new Path(hdfsPath));
		List<String> names = new ArrayList<String>();
		for (int i = 0; i < stats.length; ++i) {

			if (stats[i].isFile() && stats[i].getPath().toString().endsWith(fileSuffix)) {
				// regular file
				names.add(stats[i].getPath().toString());
				System.out.println("FILE-->" + stats[i].getPath().toString());
			}
		}

		fs.close();
		return names;
	}

	public static List<Map<String, String>> listHDFSAttributes(String dbUser, String hdfsPath, String fileHeader,
			String fileSuffix,String ha) {

		/*
		 * if (org.apache.commons.lang3.StringUtils.isBlank(filePath)) { return new
		 * ArrayList<String>(); }
		 */

		List<Map<String, String>> attributeList = new ArrayList<Map<String, String>>();

		Configuration conf = getConfiguration(ha);
		FileSystem fs = null;
		try {
			fs = FileSystem.get(URI.create(hdfsPath), conf, dbUser);
			FileStatus[] stats = fs.listStatus(new Path(hdfsPath));
			for (int i = 0; i < stats.length; ++i) {

				if (stats[i].isFile() && stats[i].getPath().toString().endsWith(fileSuffix)) {

					Map<String, String> attributeMap = new HashMap<String, String>();

					attributeMap.put("hdfsPath", stats[i].getPath().toString());
					attributeMap.put("hdfsFileName", stats[i].getPath().getName());
					attributeMap.put("hdfsFileSize", String.valueOf(stats[i].getLen()));
					attributeList.add(attributeMap);
					logger.info(String.format("预处理时，获取HDFS[%s]文件大小[%d]M",stats[i].getPath().toString(),(stats[i].getLen()/1024/1024)));	
				}
			}
		} catch (IOException  e) {
			logger.error("预处理时，获取HDFS文件属性时发生异常");
			e.printStackTrace();
		}catch ( InterruptedException e) {
			logger.error("预处理时，获取HDFS文件属性时发生异常");
			e.printStackTrace();
		} finally {
			if (fs != null)
				try {
					fs.close();
				} catch (IOException e) {
					logger.error("关闭 FileSystem 发生异常");
					e.printStackTrace();
				}
		}

		return attributeList;
	}

	public static void readHDFS() {
		try {
			String dsf = "hdfs://172.16.1.223:8020/tmp/11.txt";
			Configuration conf = new Configuration();

			FileSystem fs = FileSystem.get(URI.create(dsf), conf, "hdfs");
			FSDataInputStream hdfsInStream = fs.open(new Path(dsf));
			// IOUtils.copyBytes(hdfsInStream, System.out, 4096, false);

			// ---------------------------
			InputStreamReader isr = new InputStreamReader(hdfsInStream, "utf-8");
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			int num = 0;
			while ((line = br.readLine()) != null) {
				if (num++ == 10)
					break;
				System.out.println(num + "-->" + line);
			}

			// ----------------------
			fs.close();
			System.out.println("************************");
		} catch (IOException e) {
			e.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}
	/**
	 * 获取文件的前n条数据放到list里
	 * 
	 * @param filePath         文件路径
	 * @param fileFrontLength  前n条
	 * @param strFileCharacter 字符集
	 * @param splitTag         分隔符
	 * @param fileHeader       是否有头文件
	 * @param fileSuffix       文件后缀
	 * @return
	 * @throws Exception
	 */
	public static List<String> getHDFSFieldNames(String dbUser, String hdfsPath, 
			String fileCharacter, String splitTag, String fileHeader,String ha) {
		// fileHeader 是否有头文件 Y:有头文件，N无头文件有列名，T无头文件无列名
		List< String> fieldList = new ArrayList<String>();
		Configuration conf =getConfiguration(ha);

		BufferedReader br = null;
		FileSystem fs = null;
		FSDataInputStream hdfsInStream = null;
		InputStreamReader isr = null;
		String line = null;
		try {
			fs = FileSystem.get(URI.create(hdfsPath), conf, dbUser);
			hdfsInStream = fs.open(new Path(hdfsPath));
			isr = new InputStreamReader(hdfsInStream, fileCharacter);
			br = new BufferedReader(isr);

		/*	if (fileHeader.equals("Y")) {
				// Y:有头文件 功能未实现 2018-11-24

			} else if (fileHeader.equals("N")) {
				// N:无头文件有列名 功能未实现 2018-11-24

			} else if (fileHeader.equals("T")) {*/
                 boolean  b=fileHeader.equals("T")?true:false;
				String[] lines = null;
				while ((line = br.readLine()) != null) {
						
					lines = line.split(splitTag);
					if (null != lines && lines.length >= 1) {
				
						for (int j = 0; j < lines.length; j++) {
							//fileList.put("NAME" + (j + 1), lines[j]);
							String fileName=lines[j];
							if(b) {
								fileName="NAME" + (j + 1);
							}
							fieldList.add(fileName);
						}
						
					}
					break;
				}
			//}
		} catch (IllegalArgumentException e) {
			logger.error("HFDS获取列名，读取HDFS文件异常！");
			e.printStackTrace();
		} catch (IOException e) {
			logger.error("HFDS获取列名，读取HDFS文件异常！");
			e.printStackTrace();
		}catch (InterruptedException e) {
			logger.error("HFDS获取列名，读取HDFS文件异常！");
			e.printStackTrace();
		}finally {
			if (br != null)
				try {
					br.close();
				} catch (IOException e) {
					logger.error("HFDS获取列名，关闭BufferedReader异常！");
					e.printStackTrace();
				}
			if (isr != null)
				try {
					isr.close();
				} catch (IOException e) {
					logger.error("HFDS获取列名，关闭InputStreamReader异常！");
					e.printStackTrace();
				}
			if (hdfsInStream != null)
				try {
					hdfsInStream.close();
				} catch (IOException e) {
					logger.error("HFDS获取列名，关闭FSDataInputStream异常！");
					e.printStackTrace();
				}
			if (fs != null)
				try {
					fs.close();
				} catch (IOException e) {
					logger.error("HFDS获取列名，关闭FileSystem异常！");
					e.printStackTrace();
				}
		}

		return fieldList;
	}
	/**
	 * 获取文件的前n条数据放到list里
	 * 
	 * @param filePath         文件路径
	 * @param fileFrontLength  前n条
	 * @param strFileCharacter 字符集
	 * @param splitTag         分隔符
	 * @param fileHeader       是否有头文件
	 * @param fileSuffix       文件后缀
	 * @return
	 * @throws Exception
	 */
	public static List<Map<String, String>> getListMapByFile(String dbUser, String hdfsPath, long fileFrontLength,
			String fileCharacter, String splitTag, String fileHeader, String fileSuffix,String ha) {
		// fileHeader 是否有头文件 Y:有头文件，N无头文件有列名，T无头文件无列名
		List<Map<String, String>> fileList = new ArrayList<Map<String, String>>();
		Configuration conf = getConfiguration(ha);

		BufferedReader br = null;
		FileSystem fs = null;
		FSDataInputStream hdfsInStream = null;
		InputStreamReader isr = null;
		String line = null;
		int num = 0;
		try {
			fs = FileSystem.get(URI.create(hdfsPath), conf, dbUser);
			hdfsInStream = fs.open(new Path(hdfsPath));
			isr = new InputStreamReader(hdfsInStream, fileCharacter);
			br = new BufferedReader(isr);

			if (fileHeader.equals("Y")) {
				// Y:有头文件 功能未实现 2018-11-24

			} else if (fileHeader.equals("N")) {
				// N:无头文件有列名 
				String[] lines = null;
				HashMap<Integer,String> filedMap=new HashMap<Integer,String>();
				while ((line = br.readLine()) != null) {
					num++;
					lines = line.split(splitTag);
					if (num == fileFrontLength)
						break;
					if (null != lines && lines.length >= 1) {
					if(num==1) {
						for(int i=0;i<lines.length;i++) {
							filedMap.put(i, lines[i]);
						}
						continue ;
					}
						HashMap<String, String> colsMap = new HashMap<String, String>();
						for (int j = 0; j < lines.length; j++) {
							colsMap.put(filedMap.get(j), lines[j]);
						}
						fileList.add(colsMap);
					}

				}
			} else if (fileHeader.equals("T")) {

				String[] lines = null;
				while ((line = br.readLine()) != null) {
					if (num++ == fileFrontLength)
						break;
					lines = line.split(splitTag);
					if (null != lines && lines.length >= 1) {
						LinkedHashMap<String, String> colsMap = new LinkedHashMap<String, String>();
						for (int j = 0; j < lines.length; j++) {
							colsMap.put("NAME" + (j + 1), lines[j]);
						}
						fileList.add(colsMap);
					}

				}
			}
		} catch (IllegalArgumentException e) {
			logger.error("HFDS扫描文件时，读取HDFS文件异常！");
			e.printStackTrace();
		} catch (IOException e) {
			logger.error("HFDS扫描文件时，读取HDFS文件异常！");
			e.printStackTrace();
		}catch (InterruptedException e) {
			logger.error("HFDS扫描文件时，读取HDFS文件异常！");
			e.printStackTrace();
		}finally {
			if (br != null)
				try {
					br.close();
				} catch (IOException e) {
					logger.error("HFDS扫描文件时，关闭BufferedReader异常！");
					e.printStackTrace();
				}
			if (isr != null)
				try {
					isr.close();
				} catch (IOException e) {
					logger.error("HFDS扫描文件时，关闭InputStreamReader异常！");
					e.printStackTrace();
				}
			if (hdfsInStream != null)
				try {
					hdfsInStream.close();
				} catch (IOException e) {
					logger.error("HFDS扫描文件时，关闭FSDataInputStream异常！");
					e.printStackTrace();
				}
			if (fs != null)
				try {
					fs.close();
				} catch (IOException e) {
					logger.error("HFDS扫描文件时，关闭FileSystem异常！");
					e.printStackTrace();
				}
		}

		return fileList;
	}
	
	public static Long  getHDFSFileLine(String dbUser, String hdfsPath,String fileCharacter,String ha) {

		FileSystem fs=null;
		FSDataInputStream hdfsInStream=null;
		InputStreamReader isr =null;
		LineNumberReader lr=null;
		long num=0L;
		Long start=System.currentTimeMillis();
		try {
			Configuration conf = getConfiguration(ha);

			fs = FileSystem.get(URI.create(hdfsPath), conf, dbUser);
			 hdfsInStream = fs.open(new Path(hdfsPath));
			 isr = new InputStreamReader(hdfsInStream, fileCharacter);
			
			 lr=new LineNumberReader(isr);
			lr.skip(Long.MAX_VALUE);
			num=lr.getLineNumber();
			logger.info(String.format("获取HDFS[%s]行数[%d]行，耗时[%f]秒", hdfsPath,num,(System.currentTimeMillis()-start)/1000.0	));
		} catch (IllegalArgumentException e) {
			logger.error(String.format("获取HDFS[%s]行数，异常", hdfsPath));
			e.printStackTrace();
		} catch (IOException e) {
			logger.error(String.format("获取HDFS[%s]行数，异常", hdfsPath));
			e.printStackTrace();
		} catch (InterruptedException e) {
			logger.error(String.format("获取HDFS[%s]行数，异常", hdfsPath));
			e.printStackTrace();
		}finally {
			if(lr!=null)
				try {
					lr.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			if(isr!=null)
				try {
					isr.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			if(hdfsInStream!=null)
				try {
					hdfsInStream.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			if(fs!=null)
				try {
					fs.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
		}
		
		return  num;
	}
	 /**
     * 执行系统命令, 返回执行结果
     *
     * @param shell 需要执行的命令
	 * @throws IOException 
	 * @throws InterruptedException 
     */
    public static boolean execShell(String[] shell) throws IOException, InterruptedException {
        StringBuilder result = new StringBuilder();
        StringBuilder errorResult = new StringBuilder();
        boolean  bResult=false;
        Process process = null;
        BufferedReader bufrIn = null;
        BufferedReader bufrError = null;

        try {
            // 执行命令, 返回一个子进程对象（命令在子进程中执行）
            process = Runtime.getRuntime().exec(shell);

            // 方法阻塞, 等待命令执行完成（成功会返回0）
            process.waitFor();

            // 获取命令执行结果, 有两个结果: 正常的输出 和 错误的输出
            bufrIn = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"));
            bufrError = new BufferedReader(new InputStreamReader(process.getErrorStream(), "UTF-8"));

            // 读取输出
            String line = null;
            while ((line = bufrIn.readLine()) != null) {
                result.append(line).append('\n');
            }
            while ((line = bufrError.readLine()) != null) {
            	errorResult.append(line).append('\n');
                
            }
            result.append(errorResult);
            //判断是非执行成功
             if(errorResult.length()==0) {
            	 bResult=true;
             }
             
        } finally {
            closeStream(bufrIn);
            closeStream(bufrError);

            // 销毁子进程
            if (process != null) {
                process.destroy();
            }
            logger.info(String.format("执行[%s]命令,返回结果[%s]", Arrays.toString(shell),result.toString()));
        }

        // 返回执行结果
        return bResult;
    }
    
    private static void closeStream(Closeable stream) {
        if (stream != null) {
            try {
                stream.close();
            } catch (Exception e) {
                // nothing
            }
        }
    }
	public static void main(String[] args) throws Exception {
		//String hdfsPath = "hdfs://172.16.1.223:8020/tmp/11.txt";
		
	}
}