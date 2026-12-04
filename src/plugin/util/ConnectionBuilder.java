package plugin.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.apache.log4j.Logger;

import com.zhhr.util.JdbcUtil;

public class ConnectionBuilder {

	private static Logger logger = Logger.getLogger(ConnectionBuilder.class);

	public Connection makeMysqlConnection()
			throws Exception {

		Connection conn = null;
		Map<String, String> map = null;
		try {
			map = getProperty();
		} catch (IOException e) {
			e.printStackTrace();
		}
		String url = map.get("jdbc.url");
		String user = map.get("jdbc.username");
		String pass = map.get("jdbc.password");
		String driName = "com.mysql.jdbc.Driver";
		logger.debug(url);
		Class.forName(driName);// 指定连接类型
		conn = DriverManager.getConnection(url, user, pass);// 获取连接
		logger.info("获取MYSQL数据库连接成功！！");
		return conn;

	}

	/**
	 * 读取配置文件获得Map
	 * 
	 * @param filePath
	 * @return
	 * @throws IOException
	 */
	public static Map<String, String> getProperty() throws IOException {
		Map<String, String> m = new HashMap<String, String>();
		Properties p = new Properties();
		InputStream inputStream = JdbcUtil.class.getClassLoader()
				.getResourceAsStream("jdbc.properties");
		p.load(inputStream);
		inputStream.close();
		Enumeration<?> e = p.propertyNames();
		while (e.hasMoreElements()) {
			String k = (String) e.nextElement();
			String v = (String) p.getProperty(k);
			m.put(k, v);
		}

		return m;
	}

}
