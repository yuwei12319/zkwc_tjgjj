package com.sybase.maskcore;

import static java.lang.System.currentTimeMillis;
import static java.lang.System.out;
import static java.sql.DriverManager.getConnection;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import beans.JavaClassReaderInterface;

import com.core.scan.MaskingInfo;
import com.core.utils.Helper;

/**
 * Created by zeliang.zhang on 2017/2/8.
 */
@SuppressWarnings("unused")
public class dbtrans {

	private String srcServer = "";
	private String srcPort = "";
	private String srcDB = "";
	private String srcUser = "";
	private String srcPassword = "";

	private String destServer = "";
	private String destPort = "";
	private String destDB = "";
	private String destUser = "";
	private String destPassword = "";

	private String filePath = "d:/download";
	private int pageRow = 200000;
	private int fetchSize = 10000;
	private int threadNum = 10;
	private String filterTable = "";

	private String delimiter = "";
	private String funcName = "dbtodb";
	private String sensitive = "wdi_data.F1971;wdi_data.F2001";
	private String exportFile = "d:/download/ddlgen.sql";

	private String bcpCmd = "bcp"; // bcp_r64
	private String rulesPath = "";
	private String interfaceUrl = "";
	private String table_id = "";

	private String suffix = "txt";
	private String encoding = "UTF-8";

	private String maskCols = "";
	private String clReaders = "";
	private String objectMap = "";

	public void setmaskCols(String maskCols) {
		this.maskCols = maskCols;
	}

	public void setclReaders(String clReaders) {
		this.clReaders = clReaders;
	}

	public void setobjectMap(String objectMap) {
		this.objectMap = objectMap;
	}

	public void setsuffix(String suffix) {
		this.suffix = suffix;
	}

	public void setencoding(String encoding) {
		this.encoding = encoding;
	}

	public void setrulesPath(String rulesPath) {
		this.rulesPath = rulesPath;
	}

	public void setinterfaceUrl(String interfaceUrl) {
		this.interfaceUrl = interfaceUrl;
	}

	public void settable_id(String table_id) {
		this.table_id = table_id;
	}

	public void setbcpCmd(String bcpCmd) {
		this.bcpCmd = bcpCmd;
	}

	public void setsrcServer(String srcServer) {
		this.srcServer = srcServer;
	}

	public void setsrcPort(String srcPort) {
		this.srcPort = srcPort;
	}

	public void setsrcDB(String srcDB) {
		this.srcDB = srcDB;
	}

	public void setsrcUser(String srcUser) {
		this.srcUser = srcUser;
	}

	public void setsrcPassword(String srcPassword) {
		this.srcPassword = srcPassword;
	}

	public void setdestServer(String destServer) {
		this.destServer = destServer;
	}

	public void setdestPort(String destPort) {
		this.destPort = destPort;
	}

	public void setdestDB(String destDB) {
		this.destDB = destDB;
	}

	public void setdestUser(String destUser) {
		this.destUser = destUser;
	}

	public void setdestPassword(String destPassword) {
		this.destPassword = destPassword;
	}

	public void setpageRow(int pageRow) {
		this.pageRow = pageRow;
	}

	public void setfetchSize(int fetchSize) {
		this.fetchSize = fetchSize;
	}

	public void setthreadNum(int threadNum) {
		this.threadNum = threadNum;
	}

	public void setfilterTable(String filterTable) {
		this.filterTable = filterTable;
		out.println("设定后 filterTable 值：" + this.filterTable);
	}

	public void setfuncName(String funcName) {
		this.funcName = funcName;
	}

	public void setfilePath(String filePath) {
		this.filePath = filePath;
	}

	public void setdelimiter(String delimiter) {
		this.delimiter = delimiter;
	}

	public void setsensitive(String sensitive) {
		this.sensitive = sensitive;
	}

	public void setexportFile(String exportFile) {
		this.exportFile = exportFile;
	}

	public static String s2unicode(String string) {

		StringBuffer unicode = new StringBuffer();

		for (int i = 0; i < string.length(); i++) {

			// 取出每一个字符
			char c = string.charAt(i);

			// 转换为unicode
			unicode.append("&#x" + Integer.toHexString(c) + ";");
		}

		return unicode.toString();
	}

	public static final String encryptPassword(String password) {
		int RADIX = 16;
		String SEED = "0933910847463829827159347601486730416058";

		if (password == null)
			return "";
		if (password.length() == 0)
			return "";

		BigInteger bi_passwd = new BigInteger(password.getBytes());

		BigInteger bi_r0 = new BigInteger(SEED);
		BigInteger bi_r1 = bi_r0.xor(bi_passwd);

		return bi_r1.toString(RADIX);
	}

	public static final String decryptPassword(String encrypted) {
		int RADIX = 16;
		String SEED = "0933910847463829827159347601486730416058";

		if (encrypted == null)
			return "";
		if (encrypted.length() == 0)
			return "";

		BigInteger bi_confuse = new BigInteger(SEED);

		try {
			BigInteger bi_r1 = new BigInteger(encrypted, RADIX);
			BigInteger bi_r0 = bi_r1.xor(bi_confuse);

			return new String(bi_r0.toByteArray());
		} catch (Exception e) {
			return "";
		}
	}

	public void dbtran() throws Exception {
		Connection srcConn = null;
		Connection destConn = null;
		ResultSet dbrst = null, dbrst3 = null;
		Statement dbsql = null, dbsql2 = null, dbsql3 = null;

		try {
			Class.forName("net.sourceforge.jtds.jdbc.Driver").newInstance();
			//Class.forName("com.sybase.jdbc4.jdbc.SybDriver").newInstance();//原厂驱动
			long beginTime = currentTimeMillis();
			if (!funcName.equals("filetodb")) {
				srcConn = getConnection("jdbc:jtds:sybase://" + srcServer + ":"
						+ srcPort + "/" + srcDB, srcUser, srcPassword);
			}
			
			/*if (!funcName.equals("filetodb")) {//原厂驱动写法  String url = "jdbc:sybase:Tds:localhost:5000/master";  
				srcConn = getConnection("jdbc:sybase:Tds:" + srcServer + ":"
						+ srcPort + "/" + srcDB, srcUser, srcPassword);
			}*/
			String s = "", t = "", tabName = "", cmdStr = "", srcFile = "";
			int i = 0, j = 0;
			long rowcnt = 0;

			if (funcName.equals("filetodb")) {

				File file = new File(filePath);
				if (file.exists()) {
					File[] files = file.listFiles();
					for (File file2 : files) {
						if (!file2.isDirectory()) {
							srcFile = file2.getAbsolutePath();

							tabName = srcFile;
							i = tabName.indexOf("." + suffix);
							if (i == tabName.length() - suffix.length() - 1) {
								i = tabName.indexOf(".");
								if (i > 0)
									tabName = tabName.substring(0, i);

								i = tabName.indexOf("-");
								if (i > 0)
									tabName = tabName.substring(0, i);

								out.println("tabName:" + tabName);
								i = tabName.lastIndexOf("\\");
								if (i > 0)
									tabName = tabName.substring(i + 1, tabName
											.length());

								i = tabName.lastIndexOf("/");
								if (i > 0)
									tabName = tabName.substring(i + 1, tabName
											.length());
								if (filterTable.indexOf(tabName + ";") >= 0
										|| filterTable.length() == 0) {
									cmdStr = bcpCmd + " " + destDB + ".dbo."
											+ tabName + " in " + srcFile
											+ " -U" + destUser + " -P"
											+ destPassword + " -S" + destServer;
									if (delimiter.length() > 0)
										cmdStr = cmdStr + " -t\"" + delimiter
												+ "\"";
									cmdStr = cmdStr + " -c";
									out.println(cmdStr);

									beginTime = System.currentTimeMillis();

									sybutil sutil = new sybutil();
									
									sutil.commandStr(cmdStr);

									long endTime = System.currentTimeMillis();

									out.println("用时:"
											+ (endTime - beginTime) + " ms ");
								}
							}
						}
					}
				}
			} else // dbtodb or dbtofile
			{
				int threadPage = 0;
				int lastpage = 0;

				dbsql = srcConn.createStatement();
				dbsql2 = srcConn.createStatement();
				dbsql3 = srcConn.createStatement();

				String[] tab = sensitive.split(";");
				String mfilter = "", pwd = "";
				pwd = encryptPassword(srcPassword);

				out.println("filterTable=:" + filterTable);
				if (filterTable.length() > 0) {
					out.println("process mfilter");
					mfilter = " and name in ('"
							+ filterTable.replace(";", "','") + "')";
					out.println("mfilter:" + mfilter);
				}

				s = "select a.name,a.type,b.rowcnt from sysobjects a left join systabstats b on object_id(a.name)=b.id where a.type in ('V','U','P')  and not (name like 'syblicense%' or name like 'jdbc%' or name like 'sys%' or name like 'mon%' or name like 'sp%' or name like 'v%') "
						+ mfilter;
				out.println(s);

				dbrst = dbsql.executeQuery(s);
				while (dbrst.next()) {
					tabName = dbrst.getString("name");
					// t=dbrst.getString("type");
					rowcnt = dbrst.getInt("rowcnt");
					out.println("table:" + tabName + " rowcnt:" + rowcnt);


					String sql = "", file = "", field = "";
					sql = "SELECT a.name FROM syscolumns a LEFT JOIN systypes b ON a.usertype = b.usertype INNER JOIN sysobjects d ON a.id = d.id AND d.name <> 'dtproperties' LEFT JOIN syscomments e ON a.cdefault = e.id WHERE d.name = '"
							+ tabName + "'";

					dbrst3 = dbsql3.executeQuery(sql);
					while (dbrst3.next()) {
						field = field + dbrst3.getString(1) + ",";
					}
					field = field.substring(0, field.length() - 1);
					dbrst3.close();

					sql = "select * from " + tabName;

					beginTime = System.currentTimeMillis();

					if (funcName.equals("dbtodb"))
					{
						//库到库效率太慢,代码删除
					}else {
						out.println("表:"+sensitive + "后缀名:" + suffix + "  编码:"+encoding);
						Reader reader=null;
						PreparedStatement ps = null;

						int colCnt=0,len=0;
						String result="",u="";
						char buffer[] =new char [10 * 1024 * 1024];
						String fileName;
						if(null==suffix || "".equals(suffix.trim())){
							fileName = filePath+tabName;
						}else{
							fileName = filePath+tabName+"."+suffix;
						}
						BufferedWriter fw = new BufferedWriter(new OutputStreamWriter(  
				                new FileOutputStream(fileName), encoding)); 
						//获取所有的脱敏列
						MaskingInfo maskingInfo = null;
						Helper helper = new Helper();
						try {
							maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,table_id);
						} catch (Exception e) {
							System.out.println("加载算法失败!");
							return;
						}
						JavaClassReaderInterface[] clReaders;

						List maskCols = (List)maskingInfo.getMaskCols();
						//获取所有的算法
						clReaders= (JavaClassReaderInterface[])maskingInfo.getClReaders();
						
						sql = "select * from "+tabName;
						ps = (PreparedStatement) srcConn.prepareStatement(sql,ResultSet.TYPE_FORWARD_ONLY,ResultSet.CONCUR_READ_ONLY);
						ps.setFetchSize(10000);
						ps.setFetchDirection(ResultSet.FETCH_REVERSE);
						dbrst = ps.executeQuery();
						out.println(Integer.MIN_VALUE);

						ResultSetMetaData myfield = dbrst.getMetaData();
						colCnt = myfield.getColumnCount();

						out.println("start.loop..");

						while (dbrst.next()) {
							i = i + 1;
							result="";

							for (j = 1; j <= colCnt; j++) {
								s = myfield.getColumnName(j);

								t = myfield.getColumnTypeName(j).toLowerCase();

								if (t.equals("image")||t.equals("text")||t.equals("text")) {
									reader =dbrst.getCharacterStream(s);
									if (reader!=null)
									{
										while ((len=reader.read(buffer))>0){
											fw.write(buffer,0,len);
										}
									}

								} else {
									u=dbrst.getString(s);
									if (u==null) u="";
									//if (t.equals("datetime")) u=u.replace("1900-01-01 ","");
									
									if (maskCols.size() > 0) {

										int index = maskCols.indexOf(s);
										if (index >= 0) {
											u = clReaders[index].encrypt(u);
										}
									}

									fw.write(u);
								}

								if (j < colCnt)
									fw.write(delimiter);
								else
									fw.write("\n");
							}
							if(i%10000 == 0){
								out.println("batch..."+String.valueOf(i));
							}
						}
						fw.close();
						out.println(i);
					}

					long endTime = System.currentTimeMillis();
					out.println(file+" 用时:" + (endTime - beginTime) + "毫秒");

				}
			}

			long endTime = System.currentTimeMillis();
			out.println("全部任务结束，用时:" + (endTime - beginTime) + "毫秒 ");

		}finally {
			if (dbrst != null)
				dbrst.close();
			if (dbsql != null)
				dbsql.close();
			if (dbsql2 != null)
				dbsql2.close();
			if (dbsql3 != null)
				dbsql2.close();
			if (srcConn != null)
				srcConn.close();
			if (destConn != null)
				destConn.close();
		}
	}

	public void exportdb() throws Exception {
		String cmdStr = "", ret = "";
		cmdStr = "ddlgen -U" + srcUser + " -P" + srcPassword + " -S"
				+ srcServer + ":" + srcPort + " -D" + srcDB + " -O"
				+ exportFile;
		out.println(cmdStr);

		sybutil sutil = new sybutil();
		sutil.commandStr(cmdStr);
	}

	public void createdb() throws IOException, SQLException {
		String cmdStr = "";
		cmdStr = "ddlgen -U" + srcUser + " -P" + srcPassword + " -S"
				+ srcServer + ":" + srcPort + " -D" + srcDB;
	}

	public static void main(String[] args) throws Exception{}
}
